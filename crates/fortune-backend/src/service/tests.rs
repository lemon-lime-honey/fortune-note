use super::*;

fn sample_profile(name: &str, gender: &str, tz: Option<&str>) -> CreateProfileParams {
    CreateProfileParams {
        name: name.to_string(),
        gender: gender.to_string(),
        birth_year: 1995,
        birth_month: 10,
        birth_day: 25,
        birth_hour: 14,
        birth_minute: 30,
        birth_second: 15.0,
        latitude: 37.5665,
        longitude: 126.9780,
        timezone_id: tz.map(str::to_string),
        notes: Some("비고".to_string()),
    }
}

fn sample_horary(title: &str, querent_profile_id: Option<String>) -> CreateHoraryParams {
    CreateHoraryParams {
        title: title.to_string(),
        category: "career".to_string(),
        question_text: "신규 프로젝트 계약을 지금 체결하는 것이 유리한가?".to_string(),
        query_year: 2026,
        query_month: 9,
        query_day: 21,
        query_hour: 15,
        query_minute: 45,
        query_second: 30.0,
        latitude: 37.5665,
        longitude: 126.9780,
        timezone_id: None,
        querent_profile_id,
        result_notes: None,
    }
}

fn init_service_with_profile(
    name: &str,
    gender: &str,
    tz: Option<&str>,
) -> (FortuneBackendService, Profile) {
    let service = FortuneBackendService::new(":memory:").unwrap();
    let profile = service.create_profile(sample_profile(name, gender, tz)).unwrap();
    (service, profile)
}

fn single_horary_backup_json(id: &str, category: &str, querent_id: Option<&str>) -> String {
    serde_json::json!({
        "app": "fortune-note", "version": 1, "exported_at": "2026-10-14T00:00:00Z",
        "profiles": [],
        "horary_questions": [{
            "id": id, "title": "백업검증", "category": category, "question_text": "q",
            "query_year": 2026, "query_month": 1, "query_day": 1,
            "query_hour": 12, "query_minute": 0, "query_second": 0.0,
            "latitude": 37.5, "longitude": 127.0, "timezone_id": "Asia/Seoul",
            "querent_profile_id": querent_id, "result_notes": "",
            "created_at": "2026-10-14T00:00:00Z", "updated_at": "2026-10-14T00:00:00Z"
        }]
    })
    .to_string()
}

#[test]
fn test_service_profile_and_markdown_flow() {
    let (service, profile) = init_service_with_profile("테스트 인물", "female", None);
    assert_eq!(profile.timezone_id, "Asia/Seoul");

    let chart = service.calculate_profile_chart(&profile.id).unwrap();
    assert_eq!(chart.saju.daeun_periods.len(), 10);
    assert!((chart.utc_second - 15.0).abs() < 1e-6);
    assert_eq!(service.calculate_profile_saju(&profile.id).unwrap().saju.daeun_periods.len(), 10);
    assert_eq!(service.calculate_profile_western(&profile.id, None).unwrap().western.planets.len(), 7);
    assert_eq!(service.calculate_profile_vedic(&profile.id).unwrap().vedic.vargas.len(), 19);

    let saju_md = service.export_profile_saju_markdown(&profile.id).unwrap();
    assert!(saju_md.contains("테스트 인물") && saju_md.contains("사주팔자") && !saju_md.contains("Western Tropical"));

    let western_md = service.export_profile_western_markdown(&profile.id, None).unwrap();
    assert!(western_md.contains("Western Tropical Natal Chart") && western_md.contains("Major Aspects"));

    let vedic_md = service.export_profile_vedic_markdown(&profile.id).unwrap();
    assert!(vedic_md.contains("Vedic Sidereal & Vargas") && vedic_md.contains("Vimshottari Dasha Sequence"));
}

#[test]
fn test_service_horary_flow_and_querent_unlink() {
    let service = FortuneBackendService::new(":memory:").unwrap();
    let female = service.create_profile(sample_profile("여성 의뢰인", "female", Some("Asia/Seoul"))).unwrap();

    let linked = service.create_horary(sample_horary("이직 문의", Some(female.id.clone()))).unwrap();
    assert_eq!(linked.querent_profile_id, Some(female.id.clone()));
    assert_eq!(linked.timezone_id, "Asia/Seoul");

    // Regression: updating horary with querent_profile_id = None must actually unlink the profile.
    let unlinked = service.update_horary(&linked.id, sample_horary("이직 문의 (독립)", None)).unwrap();
    assert_eq!(unlinked.querent_profile_id, None, "update_horary must clear querent_profile_id when None is sent");

    let chart_female = {
        let re_linked = service.update_horary(&linked.id, sample_horary("결혼 질문", Some(female.id.clone()))).unwrap();
        service.calculate_horary_chart(&re_linked.id).unwrap()
    };
    let independent = service.create_horary(sample_horary("결혼 질문 (독립)", None)).unwrap();
    let chart_default = service.calculate_horary_chart(&independent.id).unwrap();

    let m_female = chart_female.western.traditional.unwrap().arabic_parts
        .into_iter().find(|p| p.name == "Part of Marriage").unwrap();
    let m_default = chart_default.western.traditional.unwrap().arabic_parts
        .into_iter().find(|p| p.name == "Part of Marriage").unwrap();
    assert_ne!(m_female.longitude, m_default.longitude);

    let western_md = service.export_horary_western_markdown(&independent.id).unwrap();
    assert!(western_md.contains("Western Tropical") && !western_md.contains("Prashna Lagna"));
    let prashna_md = service.export_prashna_vedic_markdown(&independent.id).unwrap();
    assert!(prashna_md.contains("Vedic Sidereal") && prashna_md.contains("Prashna Lagna"));
}

#[test]
fn test_default_house_system_and_western_json_contract() {
    let (service, p) = init_service_with_profile("하우스 검증", "male", Some("Asia/Seoul"));

    let default_out = service.calculate_profile_western(&p.id, None).unwrap();
    let regio_out = service
        .calculate_profile_western(&p.id, Some(fortune_core::WesternHouseSystem::Regiomontanus))
        .unwrap();
    let wholesign_out = service
        .calculate_profile_western(&p.id, Some(fortune_core::WesternHouseSystem::WholeSign))
        .unwrap();

    assert_eq!(default_out.western.house_cusps, regio_out.western.house_cusps);
    assert!(regio_out.western.traditional.is_some() && regio_out.western.hellenistic.is_none());
    assert!(wholesign_out.western.hellenistic.is_some() && wholesign_out.western.traditional.is_none());

    let parsed: serde_json::Value = serde_json::to_value(&regio_out).unwrap();
    let trad = &parsed["western"]["traditional"];
    assert!(!trad["antiscia"].as_array().unwrap().is_empty());
    assert_eq!(trad["cusp_dignities"].as_array().unwrap().len(), 12);
    assert!(trad.get("fixed_star_conjunctions").is_some());

    let hellenistic_md = service
        .export_profile_western_markdown(&p.id, Some(fortune_core::WesternHouseSystem::WholeSign))
        .unwrap();
    assert!(hellenistic_md.contains("Hellenistic Traditional Analysis (Whole Sign)"));
    assert!(!hellenistic_md.contains("Total Score"));
}

#[test]
fn test_backup_restore_and_rollback_on_fk_failure() {
    let s1 = FortuneBackendService::new(":memory:").unwrap();
    let p1 = s1.create_profile(sample_profile("사용자A", "male", None)).unwrap();
    s1.create_horary(sample_horary("이직 성공 여부", Some(p1.id.clone()))).unwrap();

    let backup_json = s1.export_backup_json().unwrap();
    let s2 = FortuneBackendService::new(":memory:").unwrap();
    let summary = s2.import_backup_json(&backup_json, true).unwrap();
    assert_eq!((summary.imported_profiles, summary.imported_horary), (1, 1));
    assert_eq!(s2.list_horary(None, None).unwrap()[0].querent_profile_id, Some(p1.id.clone()));

    let invalid_backup = single_horary_backup_json("bad-h", "career", Some("non-existent-profile"));
    assert!(validate_backup_json(&invalid_backup).is_err());
    assert!(s2.import_backup_json(&invalid_backup, true).is_err());
    assert_eq!(s2.list_profiles(None).unwrap().len(), 1, "Rollback must preserve existing profiles");

    // Regression: duplicate IDs in a single backup with replace_existing=true must upsert without UNIQUE error.
    let dup_backup = serde_json::json!({
        "app": "fortune-note", "version": 1, "exported_at": "2026-10-14T00:00:00Z",
        "profiles": [
            {
                "id": "dup-1", "name": "초기", "gender": "male",
                "birth_year": 1990, "birth_month": 5, "birth_day": 15,
                "birth_hour": 12, "birth_minute": 0, "birth_second": 0.0,
                "latitude": 37.5, "longitude": 127.0, "timezone_id": "Asia/Seoul",
                "notes": "", "created_at": "2026-10-14T00:00:00Z", "updated_at": "2026-10-14T00:00:00Z"
            },
            {
                "id": "dup-1", "name": "갱신", "gender": "male",
                "birth_year": 1990, "birth_month": 5, "birth_day": 15,
                "birth_hour": 12, "birth_minute": 0, "birth_second": 0.0,
                "latitude": 37.5, "longitude": 127.0, "timezone_id": "Asia/Seoul",
                "notes": "", "created_at": "2026-10-14T00:00:00Z", "updated_at": "2026-10-14T00:00:00Z"
            }
        ],
        "horary_questions": []
    }).to_string();
    s2.import_backup_json(&dup_backup, true).expect("Duplicate ID in backup should upsert cleanly");
    assert_eq!(s2.get_profile("dup-1").unwrap().unwrap().name, "갱신");
}

#[test]
fn test_backup_validation_and_v1_schema_compatibility() {
    let s2 = FortuneBackendService::new(":memory:").unwrap();

    // Regression: out-of-range coordinates / invalid calendar dates must be rejected by CRUD and backup restore.
    let mut bad_p = sample_profile("오류좌표", "male", None);
    bad_p.latitude = 120.0;
    assert!(s2.create_profile(bad_p).is_err());

    let mut bad_date = sample_profile("오류날짜", "male", None);
    bad_date.birth_month = 2;
    bad_date.birth_day = 30;
    assert!(s2.create_profile(bad_date).is_err());

    // Regression: future backup schema versions (> CURRENT_BACKUP_VERSION) must fail with ValidationError.
    let future_version_backup = serde_json::json!({
        "app": "fortune-note", "version": 2, "exported_at": "2026-10-14T00:00:00Z",
        "profiles": [], "horary_questions": []
    }).to_string();
    assert!(matches!(
        s2.import_backup_json(&future_version_backup, false),
        Err(FortuneBackendError::ValidationError(_))
    ));

    // Regression: v1 backup JSON schema contract (app="fortune-note", version=1, snake_case, lowercase gender,
    // plus case-insensitive gender acceptance on import).
    let case_gender_backup = serde_json::json!({
        "app": "fortune-note", "version": 1, "exported_at": "2026-10-14T00:00:00Z",
        "profiles": [{
            "id": "v1-case", "name": "기존백업호환", "gender": "Female",
            "birth_year": 1992, "birth_month": 8, "birth_day": 14,
            "birth_hour": 10, "birth_minute": 15,
            "latitude": 37.5665, "longitude": 126.9780, "timezone_id": "Asia/Seoul",
            "notes": "v1 구버전 birth_second 생략 호환", "created_at": "2026-10-14T00:00:00Z", "updated_at": "2026-10-14T00:00:00Z"
        }],
        "horary_questions": []
    }).to_string();
    s2.import_backup_json(&case_gender_backup, false).expect("v1 backup with capitalized gender and omitted birth_second must import");
    let imported_v1 = s2.get_profile("v1-case").unwrap().unwrap();
    assert_eq!(imported_v1.gender, "female");
    let reexported = s2.export_backup_json().unwrap();
    let reexported_val: serde_json::Value = serde_json::from_str(&reexported).unwrap();
    assert_eq!(reexported_val["app"], "fortune-note");
    assert_eq!(reexported_val["version"], 1);
    assert!(reexported_val["horary_questions"].is_array());
}

#[test]
fn test_horary_detail_bundle_invariants() {
    let (service, p) = init_service_with_profile("선택복사검증", "female", Some("Asia/Seoul"));
    let h = service.create_horary(sample_horary("프라슈나번들", Some(p.id.clone()))).unwrap();

    let bundle = service
        .calculate_horary_detail_bundle(&h.id, Some(fortune_core::WesternHouseSystem::Regiomontanus))
        .unwrap();
    assert_eq!(bundle.horary.id, h.id);
    assert!(bundle.western_markdown.contains("Western Tropical"));
    assert!(bundle.prashna_markdown.contains("Prashna Lagna"));
    // Prashna invariant: omit natal-only Chara Karakas, Ashtakavarga, Vimshottari Dasha, and D10/D60 vargas.
    assert!(!bundle.prashna_markdown.contains("Chara Karakas"));
    assert!(!bundle.prashna_markdown.contains("Ashtakavarga"));
    assert!(!bundle.prashna_markdown.contains("Vimshottari Dasha"));
    assert!(!bundle.prashna_markdown.contains("Dashamsha (D10)"));
}

#[test]
fn test_selective_saju_and_vedic_markdown_invariants() {
    let (service, p) = init_service_with_profile("선택복사검증", "female", Some("Asia/Seoul"));

    let saju_sel = service
        .export_profile_saju_markdown_with_options(
            &p.id,
            crate::markdown::SajuMarkdownOptions {
                include_meta: false,
                include_pillars: true,
                include_daeun: false,
            },
        )
        .unwrap();
    assert!(!saju_sel.contains("인물 기본 정보"));
    assert!(saju_sel.contains("사주팔자 명식"));
    assert!(!saju_sel.contains("10년 주기 대운 흐름"));

    let vedic_sel = service
        .export_profile_vedic_markdown_with_options(
            &p.id,
            crate::markdown::VedicMarkdownOptions {
                include_meta: false,
                include_rasi: false,
                include_indicators: false,
                include_vargas: true,
                include_dasha: false,
            },
        )
        .unwrap();
    assert!(vedic_sel.contains("Navamsha (D9)"));
    assert!(!vedic_sel.contains("Vimshottari Dasha"));
    let d9_block = vedic_sel.split("Navamsha (D9)").nth(1).unwrap().lines().nth(1).unwrap();
    assert!(!d9_block.contains('°'), "Non-D1 Vargas must not render artificial degree values: {}", d9_block);
}

fn minimal_western_markdown_opts() -> crate::markdown::WesternMarkdownOptions {
    crate::markdown::WesternMarkdownOptions {
        include_meta: false,
        include_planets: true,
        include_aspects: false,
        include_dignities: false,
        include_moon: false,
        include_hours: false,
        include_dynamic_aspects: false,
        include_receptions: false,
        include_stars: false,
        include_parts: false,
        include_profection: false,
        include_returns: false,
        include_progressions: false,
        include_transits_directions: false,
    }
}

#[test]
fn test_selective_western_markdown_invariants() {
    let (service, p) = init_service_with_profile("서양선택검증", "female", Some("Asia/Seoul"));

    let mut west_opts = minimal_western_markdown_opts();
    west_opts.include_stars = true;
    let west_sel = service
        .export_profile_western_markdown_with_options(
            &p.id,
            Some(fortune_core::WesternHouseSystem::Regiomontanus),
            west_opts,
            None,
        )
        .unwrap();
    assert!(west_sel.contains("Planetary Placements"));
    assert!(!west_sel.contains("Major Aspects"));
    assert!(!west_sel.contains("[Filtered:"), "Unqualified fixed stars must never leak into Markdown");
    assert!(!west_sel.contains("Predictive Astrology Analysis"));

    west_opts.include_profection = true;
    let d = fortune_core::CalendarDate::new(2026, 10, 25);
    let west_pred = service
        .export_profile_western_markdown_with_predictive(
            &p.id,
            Some(fortune_core::WesternHouseSystem::WholeSign),
            west_opts,
            Some((d, Some(23), Some(45))),
        )
        .unwrap();
    assert!(west_pred.contains("Annual Profection"));
    assert!(west_pred.contains("Target: 2026-10-25 23:45"));
    assert!(!west_pred.contains("Solar Arc Directions"));
}

#[test]
fn test_hellenistic_selective_angles_without_dignities() {
    let (service, p) = init_service_with_profile("헬레니즘각도복원", "female", Some("Asia/Seoul"));
    let mut opts = minimal_western_markdown_opts();
    let export_ws = |o| {
        service
            .export_profile_western_markdown_with_options(
                &p.id,
                Some(fortune_core::WesternHouseSystem::WholeSign),
                o,
                None,
            )
            .unwrap()
    };

    assert!(!export_ws(opts).contains("Hellenistic Traditional Analysis"));

    opts.include_parts = true;
    let lots_only = export_ws(opts);
    assert!(lots_only.contains("Hellenistic Traditional Analysis (Whole Sign)"));
    assert!(lots_only.contains("Independent Angles & Planetary Action Points"));
    assert!(lots_only.contains("Hellenistic Lots (Vettius Valens)"));
    assert!(!lots_only.contains("Qualitative Planet Conditions"));
}

#[test]
fn test_isp_segregated_repository_bounds() {
    let pool = crate::db::init_db(":memory:").unwrap();
    let profile_only = FortuneBackendService::with_repositories(
        crate::repository::ProfileRepository::new(pool),
        (),
        (),
    );
    let created = profile_only
        .create_profile(sample_profile("ISP분리검증", "male", Some("Asia/Seoul")))
        .unwrap();
    let saju_out = profile_only.calculate_profile_saju(&created.id).unwrap();
    assert_eq!(saju_out.saju.daeun_periods.len(), 10);
    let sa = super::compute_solar_arc_detailed(
        fortune_core::CalendarDate::new(1995, 10, 25),
        fortune_core::CalendarDate::new(2026, 10, 25),
        &[("Sun", 211.0), ("Venus", 242.0)],
    );
    assert!(sa.arc_degrees > 29.0 && !sa.contacts.is_empty());
    let md = profile_only.export_profile_western_markdown(&created.id, None).unwrap();
    assert!(md.contains("ISP분리검증"));
}

#[test]
fn test_timezone_validation_ocean_update_and_backup_normalization() {
    let (service, created) = init_service_with_profile("해양갱신", "male", None);
    assert!(service.create_profile(sample_profile("잘못된시간대", "male", Some("Mars/Olympus"))).is_err());
    assert_eq!(created.timezone_id, "Asia/Seoul");

    assert_eq!(super::fallback_tz_for_coords((37.5, 127.0), (37.5, 127.0), "Asia/Seoul"), "Asia/Seoul");
    assert_eq!(super::fallback_tz_for_coords((37.5, 127.0), (-48.8767, -123.3933), "Asia/Seoul"), "UTC");

    let mut ocean_update = sample_profile("해양갱신", "male", None);
    ocean_update.latitude = -48.8767;
    ocean_update.longitude = -123.3933;
    assert_ne!(service.update_profile(&created.id, ocean_update).unwrap().timezone_id, "Asia/Seoul");

    assert!(calculate_direct_chart(
        CalendarDateTime::new(2024, 3, 20, 12, 0, 0.0),
        GeoCoordinate::new(89.99, 0.0),
        true,
    )
    .is_ok());

    let mut untrimmed_h = sample_horary("공백카테고리", None);
    untrimmed_h.category = "  career  ".to_string();
    let saved_h = service.create_horary(untrimmed_h).unwrap();
    assert_eq!(saved_h.category, "career");
    assert_eq!(service.list_horary(Some("career"), None).unwrap().len(), 1);
    let ws_md = service
        .export_horary_western_markdown_with_house(&saved_h.id, Some(fortune_core::WesternHouseSystem::WholeSign))
        .unwrap();
    assert!(ws_md.contains("Hellenistic Traditional Analysis (Whole Sign)"));

    let empty_querent = single_horary_backup_json("h-empty", " career ", Some("   "));
    assert!(validate_backup_json(&empty_querent).is_ok());
    service.import_backup_json(&empty_querent, true).unwrap();
    let imported_h = service.get_horary("h-empty").unwrap().unwrap();
    assert_eq!(imported_h.querent_profile_id, None);
    assert_eq!(imported_h.category, "career");
}
