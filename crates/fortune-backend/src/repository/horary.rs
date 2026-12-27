use crate::db::DbPool;
use crate::models::HoraryQuestion;
use rusqlite::{Connection, Result as SqlResult, Row, ToSql};

use super::{
    delete_by_id, find_one_by_id, read_event_geo, repo_err, HoraryRepositoryTrait,
};

const HORARY_COLUMNS: &str = "id, title, category, question_text, query_year, query_month, \
    query_day, query_hour, query_minute, query_second, latitude, longitude, timezone_id, \
    querent_profile_id, result_notes, created_at, updated_at";

const INSERT_HORARY_SQL: &str = "INSERT INTO horary_questions (\
    id, title, category, question_text, query_year, query_month, \
    query_day, query_hour, query_minute, query_second, latitude, \
    longitude, timezone_id, querent_profile_id, result_notes, updated_at, created_at\
) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13, ?14, ?15, ?16, ?17)";

const UPDATE_HORARY_SQL: &str = "UPDATE horary_questions \
    SET title = ?2, category = ?3, question_text = ?4, \
        query_year = ?5, query_month = ?6, query_day = ?7, \
        query_hour = ?8, query_minute = ?9, query_second = ?10, \
        latitude = ?11, longitude = ?12, timezone_id = ?13, \
        querent_profile_id = ?14, result_notes = ?15, updated_at = ?16 \
    WHERE id = ?1";

fn row_to_horary(row: &Row<'_>) -> SqlResult<HoraryQuestion> {
    let geo = read_event_geo(row, 4)?;
    Ok(HoraryQuestion {
        id: row.get(0)?,
        title: row.get(1)?,
        category: row.get(2)?,
        question_text: row.get(3)?,
        query_year: geo.year,
        query_month: geo.month,
        query_day: geo.day,
        query_hour: geo.hour,
        query_minute: geo.minute,
        query_second: geo.second,
        latitude: geo.latitude,
        longitude: geo.longitude,
        timezone_id: geo.timezone_id,
        querent_profile_id: row.get(13)?,
        result_notes: row.get(14)?,
        created_at: row.get(15)?,
        updated_at: row.get(16)?,
    })
}

fn horary_common_params(h: &HoraryQuestion) -> [&dyn ToSql; 16] {
    [
        &h.id, &h.title, &h.category, &h.question_text, &h.query_year, &h.query_month,
        &h.query_day, &h.query_hour, &h.query_minute, &h.query_second, &h.latitude,
        &h.longitude, &h.timezone_id, &h.querent_profile_id, &h.result_notes, &h.updated_at,
    ]
}

#[derive(Clone)]
pub struct HoraryRepository {
    pool: DbPool,
}

impl HoraryRepository {
    pub fn new(pool: DbPool) -> Self {
        Self { pool }
    }

    pub(crate) fn insert_conn(conn: &Connection, item: &HoraryQuestion) -> SqlResult<()> {
        let mut bound: Vec<&dyn ToSql> = horary_common_params(item).to_vec();
        bound.push(&item.created_at);
        conn.execute(INSERT_HORARY_SQL, bound.as_slice())?;
        Ok(())
    }

    pub(crate) fn find_by_id_conn(conn: &Connection, id: &str) -> SqlResult<Option<HoraryQuestion>> {
        find_one_by_id(conn, "horary_questions", HORARY_COLUMNS, id, row_to_horary)
    }

    pub(crate) fn list_all_conn(
        conn: &Connection,
        category: Option<&str>,
        querent_id: Option<&str>,
    ) -> SqlResult<Vec<HoraryQuestion>> {
        let mut conditions = Vec::new();
        let mut params_vec: Vec<Box<dyn ToSql>> = Vec::new();

        if let Some(cat) = category.map(str::trim).filter(|c| !c.is_empty()) {
            conditions.push("category = ?");
            params_vec.push(Box::new(cat.to_string()));
        }
        if let Some(qid) = querent_id.map(str::trim).filter(|q| !q.is_empty()) {
            conditions.push("querent_profile_id = ?");
            params_vec.push(Box::new(qid.to_string()));
        }

        let where_clause = if conditions.is_empty() {
            String::new()
        } else {
            format!("WHERE {}", conditions.join(" AND "))
        };
        let sql = format!(
            "SELECT {HORARY_COLUMNS} FROM horary_questions {where_clause} ORDER BY created_at DESC"
        );
        let mut stmt = conn.prepare(&sql)?;
        let param_refs: Vec<&dyn ToSql> = params_vec.iter().map(|b| b.as_ref()).collect();
        stmt.query_map(param_refs.as_slice(), row_to_horary)?.collect()
    }

    pub(crate) fn update_conn(conn: &Connection, item: &HoraryQuestion) -> SqlResult<bool> {
        let rows = conn.execute(UPDATE_HORARY_SQL, horary_common_params(item).as_slice())?;
        Ok(rows > 0)
    }

    pub(crate) fn delete_conn(conn: &Connection, id: &str) -> SqlResult<bool> {
        delete_by_id(conn, "horary_questions", id)
    }
}

impl HoraryRepositoryTrait for HoraryRepository {
    fn insert(&self, item: &HoraryQuestion) -> Result<(), String> {
        let conn = self.pool.lock().map_err(repo_err)?;
        Self::insert_conn(&conn, item).map_err(repo_err)
    }

    fn find_by_id(&self, id: &str) -> Result<Option<HoraryQuestion>, String> {
        let conn = self.pool.lock().map_err(repo_err)?;
        Self::find_by_id_conn(&conn, id).map_err(repo_err)
    }

    fn list_all(
        &self,
        category: Option<&str>,
        querent_id: Option<&str>,
    ) -> Result<Vec<HoraryQuestion>, String> {
        let conn = self.pool.lock().map_err(repo_err)?;
        Self::list_all_conn(&conn, category, querent_id).map_err(repo_err)
    }

    fn update(&self, item: &HoraryQuestion) -> Result<bool, String> {
        let conn = self.pool.lock().map_err(repo_err)?;
        Self::update_conn(&conn, item).map_err(repo_err)
    }

    fn delete(&self, id: &str) -> Result<bool, String> {
        let conn = self.pool.lock().map_err(repo_err)?;
        Self::delete_conn(&conn, id).map_err(repo_err)
    }
}
