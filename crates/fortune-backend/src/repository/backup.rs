use crate::db::DbPool;
use crate::models::{HoraryQuestion, Profile};
use rusqlite::{Result as SqlResult, Transaction};

use super::{repo_err, BackupRepositoryTrait, HoraryRepository, ProfileRepository};

#[derive(Clone)]
pub struct SqliteBackupRepository {
    pool: DbPool,
}

impl SqliteBackupRepository {
    pub fn new(pool: DbPool) -> Self {
        Self { pool }
    }
}

fn upsert_in_tx<FUpdate, FInsert>(
    tx: &Transaction<'_>,
    exists_sql: &str,
    id: &str,
    update_fn: FUpdate,
    insert_fn: FInsert,
) -> SqlResult<()>
where
    FUpdate: FnOnce() -> SqlResult<bool>,
    FInsert: FnOnce() -> SqlResult<()>,
{
    let exists = tx.query_row(exists_sql, [id], |r| Ok(r.get::<_, i64>(0)? > 0))?;
    if exists {
        update_fn().map(|_| ())
    } else {
        insert_fn()
    }
}

impl BackupRepositoryTrait for SqliteBackupRepository {
    fn export_backup_atomic(&self) -> Result<(Vec<Profile>, Vec<HoraryQuestion>), String> {
        let mut conn = self.pool.lock().map_err(repo_err)?;
        let tx = conn.transaction().map_err(repo_err)?;
        let profiles = ProfileRepository::list_all_conn(&tx, None).map_err(repo_err)?;
        let horary_questions = HoraryRepository::list_all_conn(&tx, None, None).map_err(repo_err)?;
        Ok((profiles, horary_questions))
    }

    fn import_backup_atomic(
        &self,
        profiles: &[Profile],
        horary_questions: &[HoraryQuestion],
        replace_existing: bool,
    ) -> Result<(), String> {
        let mut conn = self.pool.lock().map_err(repo_err)?;
        let tx = conn.transaction().map_err(repo_err)?;

        if replace_existing {
            tx.execute("DELETE FROM horary_questions", []).map_err(repo_err)?;
            tx.execute("DELETE FROM profiles", []).map_err(repo_err)?;
        }

        for p in profiles {
            upsert_in_tx(
                &tx,
                "SELECT COUNT(1) FROM profiles WHERE id = ?1",
                &p.id,
                || ProfileRepository::update_conn(&tx, p),
                || ProfileRepository::insert_conn(&tx, p),
            )
            .map_err(repo_err)?;
        }
        for h in horary_questions {
            upsert_in_tx(
                &tx,
                "SELECT COUNT(1) FROM horary_questions WHERE id = ?1",
                &h.id,
                || HoraryRepository::update_conn(&tx, h),
                || HoraryRepository::insert_conn(&tx, h),
            )
            .map_err(repo_err)?;
        }

        tx.commit().map_err(repo_err)
    }
}
