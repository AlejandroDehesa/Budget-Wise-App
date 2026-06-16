# Sakila API (Flask + MariaDB)

API REST sobre la base de datos **Sakila** con endpoints para **customers** y **rentals**.
Incluye paginación, validación básica y códigos de estado HTTP (200/201/204/400/404/409/500).

## Requisitos
- Python 3.11+
- MariaDB/MySQL en `localhost:3306`
- Base de datos **Sakila** importada

## Instalación
En la carpeta del proyecto:

```bat
py -m venv venv
venv\Scripts\activate
pip install -r requirements.txt
```

## Configuración (.env)
Crear un archivo `.env` en la raíz del proyecto:

```env
DATABASE_URL=mysql+pymysql://root:TU_PASSWORD@localhost:3306/sakila
```

## Importar Sakila (oficial)
1) Descargar `sakila-db.zip` y descomprimir.
2) Abrir consola:

```bat
mysql -u root -p -h localhost -P 3306
```

3) Ejecutar (IMPORTANTE: usa `/` en Windows dentro de `SOURCE`):

```sql
SOURCE C:/RUTA/sakila-db/sakila-schema.sql;
SOURCE C:/RUTA/sakila-db/sakila-data.sql;
```

## Ejecutar la API
```bat
venv\Scripts\activate
python app.py
```

## Endpoints

### Health / DB check
- `GET /health`
- `GET /db-check`

### Customers
- `GET /api/v1/customers?page=1&size=10`
- `GET /api/v1/customers/{customerId}`
- `POST /api/v1/customers`
- `PUT /api/v1/customers/{customerId}`
- `DELETE /api/v1/customers/{customerId}`

Ejemplo POST customer:
```bat
curl -X POST "http://127.0.0.1:8080/api/v1/customers" ^
  -H "Content-Type: application/json" ^
  -d "{\"storeId\":1,\"firstName\":\"Alex\",\"lastName\":\"Starborn\",\"email\":\"alex@test.com\",\"addressId\":5,\"active\":true}"
```

### Rentals
- `GET /api/v1/rentals?page=1&size=10`
- `GET /api/v1/rentals/{rentalId}`
- `POST /api/v1/rentals`
- `PUT /api/v1/rentals/{rentalId}/return`
- `GET /api/v1/customers/{customerId}/rentals?page=1&size=10`

Ejemplo POST rental:
```bat
curl -X POST "http://127.0.0.1:8080/api/v1/rentals" ^
  -H "Content-Type: application/json" ^
  -d "{\"inventoryId\":2,\"customerId\":1,\"staffId\":1}"
```

Ejemplo RETURN:
```bat
curl -X PUT "http://127.0.0.1:8080/api/v1/rentals/16051/return"
```

## Notas
- Si un `inventoryId` ya tiene un alquiler abierto, la API devuelve `409 Conflict`.
- Paginación limitada a `size <= 100`.
