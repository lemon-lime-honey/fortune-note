use crate::db::DbPool;
use crate::models::Profile;
use rusqlite::{params, Connection, Result as SqlResult, Row, ToSql};

use super::{
    delete_by_id, escape_like_pattern, find_one_by_id, read_event_geo, repo_err,
    ProfileRepositoryTrait,
};

const PROFILE_COLUMNS: &str = "id, name, gender, birth_year, birth_month, birth_day, \
    birth_hour, birth_minute, birth_second, latitude, longitude, timezone_id, \
    notes, created_at, updated_at";

const INSERT_PROFILE_SQL: &str = "INSERT INTO profiles (\
    id, name, gender, birth_year, birth_month, birth_day, \
    birth_hour, birth_minute, birth_second, latitude, longitude, timezone_id, \
    notes, updated_at, created_at\
) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13, ?14, ?15)";

const UPDATE_PROFILE_SQL: &str = "UPDATE profiles \
    SET name = ?2, gender = ?3, birth_year = ?4, birth_month = ?5, \
        birth_day = ?6, birth_hour = ?7, birth_minute = ?8, birth_second = ?9, \
        latitude = ?10, longitude = ?11, timezone_id = ?12, \
        notes = ?13, updated_at = ?14 \
    WHERE id = ?1";

fn row_to_profile(row: &Row<'_>) -> SqlResult<Profile> {
    let geo = read_event_geo(row, 3)?;
    Ok(Profile {
        id: row.get(0)?,
        name: row.get(1)?,
        gender: row.get(2)?,
        birth_year: geo.year,
        birth_month: geo.month,
        birth_day: geo.day,
        birth_hour: geo.hour,
        birth_minute: geo.minute,
        birth_second: geo.second,
        latitude: geo.latitude,
        longitude: geo.longitude,
        timezone_id: geo.timezone_id,
        notes: row.get(12)?,
        created_at: row.get(13)?,
        updated_at: row.get(14)?,
    })
}

fn profile_common_params(p: &Profile) -> [&dyn ToSql; 14] {
    [
        &p.id, &p.name, &p.gender, &p.birth_year, &p.birth_month, &p.birth_day,
        &p.birth_hour, &p.birth_minute, &p.birth_second, &p.latitude, &p.longitude,
        &p.timezone_id, &p.notes, &p.updated_at,
    ]
}

#[derive(Clone)]
pub struct ProfileRepository {
    pool: DbPool,
}

impl ProfileRepository {
    pub fn new(pool: DbPool) -> Self {
        Self { pool }
    }

    pub(crate) fn insert_conn(conn: &Connection, profile: &Profile) -> SqlResult<()> {
        let mut bound: Vec<&dyn ToSql> = profile_common_params(profile).to_vec();
        bound.push(&profile.created_at);
        conn.execute(INSERT_PROFILE_SQL, bound.as_slice())?;
        Ok(())
    }

    pub(crate) fn find_by_id_conn(conn: &Connection, id: &str) -> SqlResult<Option<Profile>> {
        find_one_by_id(conn, "profiles", PROFILE_COLUMNS, id, row_to_profile)
    }

    pub(crate) fn list_all_conn(conn: &Connection, search: Option<&str>) -> SqlResult<Vec<Profile>> {
        if let Some(query) = search.map(str::trim).filter(|q| !q.is_empty()) {
            let pattern = format!("%{}%", escape_like_pattern(query));
            let sql = format!(
                "SELECT {PROFILE_COLUMNS} FROM profiles \
                 WHERE name LIKE ?1 ESCAPE '\\' OR notes LIKE ?1 ESCAPE '\\' \
                 ORDER BY created_at DESC"
            );
            let mut stmt = conn.prepare(&sql)?;
            return stmt.query_map(params![pattern], row_to_profile)?.collect();
        }
        let sql = format!("SELECT {PROFILE_COLUMNS} FROM profiles ORDER BY created_at DESC");
        let mut stmt = conn.prepare(&sql)?;
        stmt.query_map([], row_to_profile)?.collect()
    }

    pub(crate) fn update_conn(conn: &Connection, profile: &Profile) -> SqlResult<bool> {
        let rows = conn.execute(UPDATE_PROFILE_SQL, profile_common_params(profile).as_slice())?;
        Ok(rows > 0)
    }

    pub(crate) fn delete_conn(conn: &Connection, id: &str) -> SqlResult<bool> {
        delete_by_id(conn, "profiles", id)
    }
}

impl ProfileRepositoryTrait for ProfileRepository {
    fn insert(&self, profile: &Profile) -> Result<(), String> {
        let conn = self.pool.lock().map_err(repo_err)?;
        Self::insert_conn(&conn, profile).map_err(repo_err)
    }

    fn find_by_id(&self, id: &str) -> Result<Option<Profile>, String> {
        let conn = self.pool.lock().map_err(repo_err)?;
        Self::find_by_id_conn(&conn, id).map_err(repo_err)
    }

    fn list_all(&self, search: Option<&str>) -> Result<Vec<Profile>, String> {
        let conn = self.pool.lock().map_err(repo_err)?;
        Self::list_all_conn(&conn, search).map_err(repo_err)
    }

    fn update(&self, profile: &Profile) -> Result<bool, String> {
        let conn = self.pool.lock().map_err(repo_err)?;
        Self::update_conn(&conn, profile).map_err(repo_err)
    }

    fn delete(&self, id: &str) -> Result<bool, String> {
        let conn = self.pool.lock().map_err(repo_err)?;
        Self::delete_conn(&conn, id).map_err(repo_err)
    }
}
