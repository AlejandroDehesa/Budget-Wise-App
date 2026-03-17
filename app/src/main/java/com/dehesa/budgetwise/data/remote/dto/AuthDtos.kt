package com.dehesa.budgetwise.data.remote.dto

data class SignUpIn(val username: String, val password: String)
data class LoginIn(val username: String, val password: String)

data class UserOut(
    val id: String,
    val username: String
)
