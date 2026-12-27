use super::*;
use crate::db::init_db;

fn sample_profile(id: &str, name: &str, notes: &str) -> Profile {
    Profile {
        id: id.to_string(),
        name: name.to_string(),
        gender: "male".to_string(),
        birth_year: 1990,
        birth_month: 5,
        birth_day: 15,
        birth_hour: 9,
        birth_minute: 30,
        birth_second: 15.0,
        latitude: 37.5665,
        longitude: 126.9780,
        timezone_id: "Asia/Seoul".to_string(),
        notes: notes.to_string(),
        created_at: "2026-09-21T00:00:00Z".to_string(),
        updated_at: "2026-09-21T00:00:00Z".to_string(),
    }
}

#[test]
fn test_profile_crud_and_like_escape() {
    let pool = init_db(":memory:").expect("DB init failed");
    let repo = ProfileRepository::new(pool);

    repo.insert(&sample_profile("prof-1", "홍길동", "테스트 메모")).unwrap();
    repo.insert(&sample_profile("prof-2", "100%_특수", "언더바_테스트")).unwrap();

    let mut found = repo.find_by_id("prof-1").unwrap().expect("should find profile");
    assert_eq!(found.name, "홍길동");
    assert!((found.birth_second - 15.0).abs() < 1e-6);

    assert_eq!(repo.list_all(Some("길동")).unwrap().len(), 1);
    assert_eq!(repo.list_all(Some("%")).unwrap()[0].id, "prof-2");
    assert_eq!(repo.list_all(Some("_")).unwrap()[0].id, "prof-2");

    found.name = "이순신".to_string();
    found.updated_at = "2026-09-21T01:00:00Z".to_string();
    assert!(repo.update(&found).unwrap());
    assert_eq!(repo.find_by_id("prof-1").unwrap().unwrap().name, "이순신");
    assert!(repo.delete("prof-1").unwrap());
    assert!(repo.find_by_id("prof-1").unwrap().is_none());
}

#[test]
fn test_horary_crud() {
    let pool = init_db(":memory:").expect("DB init failed");
    let repo = HoraryRepository::new(pool);

    let mut horary = HoraryQuestion {
        id: "horary-1".to_string(),
        title: "취업 성공 여부".to_string(),
        category: "career".to_string(),
        question_text: "이번 면접에 합격할 수 있을까요?".to_string(),
        query_year: 2026,
        query_month: 9,
        query_day: 21,
        query_hour: 15,
        query_minute: 30,
        query_second: 45.0,
        latitude: 37.5665,
        longitude: 126.9780,
        timezone_id: "Asia/Seoul".to_string(),
        querent_profile_id: None,
        result_notes: String::new(),
        created_at: "2026-09-21T06:30:45Z".to_string(),
        updated_at: "2026-09-21T06:30:45Z".to_string(),
    };

    repo.insert(&horary).unwrap();
    assert_eq!(repo.list_all(Some("career"), None).unwrap().len(), 1);
    assert_eq!(repo.list_all(Some("wealth"), None).unwrap().len(), 0);

    horary.result_notes = "최종 합격".to_string();
    assert!(repo.update(&horary).unwrap());
    let reloaded = repo.find_by_id("horary-1").unwrap().unwrap();
    assert_eq!(reloaded.result_notes, "최종 합격");
    assert!(repo.delete("horary-1").unwrap());
}
