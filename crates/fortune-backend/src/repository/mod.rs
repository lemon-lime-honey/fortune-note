//! Storage-engine-independent repository traits and SQLite persistence implementations.

mod backup;
mod horary;
mod profile;

#[cfg(test)]
mod tests;

use crate::db::DbPool;
use crate::models::{HoraryQuestion, Profile};
use rusqlite::{params, Connection, Result as SqlResult, Row};

pub use backup::SqliteBackupRepository;
pub use horary::HoraryRepository;
pub use profile::ProfileRepository;

/// Storage-engine-independent contract for Profile data access operations.
pub trait ProfileRepositoryTrait: Send + Sync {
    fn insert(&self, profile: &Profile) -> Result<(), String>;
    fn find_by_id(&self, id: &str) -> Result<Option<Profile>, String>;
    fn list_all(&self, search: Option<&str>) -> Result<Vec<Profile>, String>;
    fn update(&self, profile: &Profile) -> Result<bool, String>;
    fn delete(&self, id: &str) -> Result<bool, String>;
}

/// Storage-engine-independent contract for Horary data access operations.
pub trait HoraryRepositoryTrait: Send + Sync {
    fn insert(&self, item: &HoraryQuestion) -> Result<(), String>;
    fn find_by_id(&self, id: &str) -> Result<Option<HoraryQuestion>, String>;
    fn list_all(
        &self,
        category: Option<&str>,
        querent_id: Option<&str>,
    ) -> Result<Vec<HoraryQuestion>, String>;
    fn update(&self, item: &HoraryQuestion) -> Result<bool, String>;
    fn delete(&self, id: &str) -> Result<bool, String>;
}

/// Storage-engine-independent contract for atomic full-backup export and import transactions.
pub trait BackupRepositoryTrait: Send + Sync {
    fn export_backup_atomic(&self) -> Result<(Vec<Profile>, Vec<HoraryQuestion>), String>;

    fn import_backup_atomic(
        &self,
        profiles: &[Profile],
        horary_questions: &[HoraryQuestion],
        replace_existing: bool,
    ) -> Result<(), String>;
}

pub(super) struct EventGeoRow {
    pub year: i32,
    pub month: u32,
    pub day: u32,
    pub hour: u32,
    pub minute: u32,
    pub second: f64,
    pub latitude: f64,
    pub longitude: f64,
    pub timezone_id: String,
}

pub(super) fn read_event_geo(row: &Row<'_>, offset: usize) -> SqlResult<EventGeoRow> {
    Ok(EventGeoRow {
        year: row.get(offset)?,
        month: row.get(offset + 1)?,
        day: row.get(offset + 2)?,
        hour: row.get(offset + 3)?,
        minute: row.get(offset + 4)?,
        second: row.get(offset + 5)?,
        latitude: row.get(offset + 6)?,
        longitude: row.get(offset + 7)?,
        timezone_id: row.get(offset + 8)?,
    })
}

pub(super) fn find_one_by_id<T>(
    conn: &Connection,
    table: &str,
    columns: &str,
    id: &str,
    mapper: fn(&Row<'_>) -> SqlResult<T>,
) -> SqlResult<Option<T>> {
    let sql = format!("SELECT {columns} FROM {table} WHERE id = ?1");
    let mut stmt = conn.prepare(&sql)?;
    let mut rows = stmt.query(params![id])?;
    rows.next()?.map(mapper).transpose()
}

pub(super) fn delete_by_id(conn: &Connection, table: &str, id: &str) -> SqlResult<bool> {
    let sql = format!("DELETE FROM {table} WHERE id = ?1");
    Ok(conn.execute(&sql, params![id])? > 0)
}

pub(super) fn escape_like_pattern(raw: &str) -> String {
    let mut escaped = String::with_capacity(raw.len());
    for ch in raw.chars() {
        if matches!(ch, '\\' | '%' | '_') {
            escaped.push('\\');
        }
        escaped.push(ch);
    }
    escaped
}

pub(super) fn repo_err(err: impl ToString) -> String {
    err.to_string()
}

pub(super) fn with_pool_conn<T>(
    pool: &DbPool,
    f: impl FnOnce(&Connection) -> SqlResult<T>,
) -> Result<T, String> {
    let conn = pool.lock().map_err(repo_err)?;
    f(&conn).map_err(repo_err)
}
