# Railway and Vercel deployment

## Railway API service

1. Create a new Railway project and add a Railway MySQL database.
2. Deploy the `backend/` directory using `backend/Dockerfile`.
3. Set the backend variables:

   | Variable | Value |
   |---|---|
   | `DEVSPHERE_DB_URL` | Railway MySQL JDBC URL |
   | `DEVSPHERE_DB_USER` | Railway MySQL user |
   | `DEVSPHERE_DB_PASSWORD` | Railway MySQL password |
   | `DEVSPHERE_COOKIE_SECURE` | `true` |
   | `DEVSPHERE_COOKIE_SAME_SITE` | `None` |
   | `DEVSPHERE_CORS_ALLOWED_ORIGINS` | Your Vercel domain |
   | `DEVSPHERE_STORAGE_DIR` | Persistent Railway volume mount path |
   | `DEVSPHERE_MAX_FILE_SIZE_MB` | `25` |

4. Generate a Railway public domain.
5. Confirm `https://<api-host>/api/health` returns `UP`.

## Vercel frontend

1. Import the repository and set the Vercel Root Directory to `frontend`.
2. Set `NEXT_PUBLIC_API_BASE_URL=https://<api-host>`.
3. Deploy.
4. Add the Vercel origin to `DEVSPHERE_CORS_ALLOWED_ORIGINS` on Railway.

## Database and storage

- The backend `DatabaseInitializer` creates missing V2 tables at startup.
- Use the separate `devsphere_v2` database; never point V2 at the V1 `devsphere` database.
- Railway MySQL data persists with the database volume.
- Uploaded files require a Railway persistent volume mounted at `DEVSPHERE_STORAGE_DIR`.
