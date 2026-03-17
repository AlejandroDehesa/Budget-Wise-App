package com.dehesa.budgetwise.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.dehesa.budgetwise.data.local.InMemoryStore
import com.dehesa.budgetwise.data.model.Transaction
import com.dehesa.budgetwise.data.remote.ApiClient
import com.dehesa.budgetwise.data.remote.RemoteDataSource
import com.dehesa.budgetwise.data.remote.toRemoteIn
import com.dehesa.budgetwise.data.repository.RepositoryProvider
import com.dehesa.budgetwise.ui.components.AppTopBarBack
import com.dehesa.budgetwise.ui.components.TransactionForm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun AddIncomeScreen(onSaved: () -> Unit) {
    val context = LocalContext.current

    val repo = remember { RepositoryProvider.provideTransactionRepository(context) }
    val userRepo = remember { RepositoryProvider.provideUserRepository(context) }
    val session = remember { RepositoryProvider.provideSessionManager(context) }

    val api = remember { ApiClient.create() }
    val remote = remember { RemoteDataSource(api) }

    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = { AppTopBarBack("Añadir Ingreso") { onSaved() } }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            TransactionForm(
                title = "",
                buttonText = "Guardar Ingreso",
                buttonColor = Color(0xFF2E7D32),
                onSave = { amount, category, note, date ->

                    val localUserId = session.getCurrentUserId().orEmpty()
                    if (localUserId.isBlank()) {
                        onSaved()
                        return@TransactionForm
                    }

                    val newTransaction = Transaction(
                        id = UUID.randomUUID().toString(),
                        type = "INGRESO",
                        amount = amount,
                        category = category,
                        note = note,
                        date = date
                    )

                    // 1) UI inmediata
                    InMemoryStore.transactions.add(newTransaction)

                    // 2) Guardar local (Room) + 3) Intentar subir al servidor (best-effort)
                    scope.launch(Dispatchers.IO) {
                        // Guardado local SIEMPRE
                        repo.insertForUser(newTransaction, localUserId)

                        // Subida remota: SIEMPRE usando remoteUserId (nunca localUserId)
                        runCatching {
                            val remoteUserId = userRepo.ensureRemoteUser(localUserId).getOrThrow()
                            session.setCurrentRemoteUserId(remoteUserId)
                            remote.upsertTransaction(remoteUserId, newTransaction.toRemoteIn())
                        }
                    }

                    onSaved()
                }
            )
        }
    }
}