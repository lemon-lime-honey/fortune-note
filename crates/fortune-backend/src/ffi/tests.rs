use super::*;

fn create_sample_ffi_profile(client: &FortuneClient, label: &str, is_male: bool) -> FfiProfile {
    let gender = if is_male { "male" } else { "female" }.to_string();
    let params = FfiCreateProfileParams {
        name: label.to_string(),
        gender,
        birth_year: 1991,
        birth_month: 7,
        birth_day: 21,
        birth_hour: 11,
        birth_minute: 45,
        birth_second: 0.0,
        latitude: 35.1796,
        longitude: 129.0756,
        timezone_id: Some("Asia/Seoul".to_string()),
        notes: None,
    };
    client.create_profile(params).expect("sample profile creation should succeed")
}

#[test]
fn test_client_ffi_typed_calculations_and_domain_helpers() {
    assert_eq!(fortune_backend_version(), "0.1.0");
    assert_eq!(fortune_varga_definitions().len(), 19);
    assert_eq!(fortune_zodiac_sign_names().len(), 12);
    assert_eq!(fortune_vedic_rashi_names()[0], "Mesha");
    assert_eq!(
        fortune_completed_age(
            FfiCalendarDate { year: 1990, month: 5, day: 15 },
            FfiCalendarDate { year: 2026, month: 5, day: 14 },
        ),
        35
    );
    assert!(
        fortune_validate_datetime_and_coords(FfiDateTimeCoordsInput {
            year: 2024, month: 3, day: 20, hour: 12, minute: 0, second: 0.0,
            latitude: 37.5665, longitude: 126.9780,
        })
        .is_ok()
    );
    assert!(
        fortune_validate_datetime_and_coords(FfiDateTimeCoordsInput {
            year: 2024, month: 2, day: 30, hour: 12, minute: 0, second: 0.0,
            latitude: 37.5665, longitude: 126.9780,
        })
        .is_err()
    );

    let out = fortune_calculate_direct(FfiDirectCalcRequest {
        year: 2024, month: 3, day: 20, hour: 12, minute: 0, second: 0.0,
        latitude: 37.5665, longitude: 126.9780, is_male: true,
    })
    .expect("stateless direct calculation failed");
    assert_eq!(out.timezone_id, "Asia/Seoul");
    assert_eq!(out.western.house_cusp_rulers.len(), 12);
    assert!(!out.saju.day_pillar.stem_hanja.is_empty());
    assert!(!out.vedic.vimshottari_dashas[0].start_date_formatted.is_empty());

    let client = FortuneClient::new(":memory:".to_string()).expect("client init failed");
    let client_out = client
        .calculate_direct(FfiDirectCalcRequest {
            year: 2024, month: 3, day: 20, hour: 12, minute: 0, second: 0.0,
            latitude: 37.5665, longitude: 126.9780, is_male: true,
        })
        .expect("client direct calculation failed");
    assert_eq!(client_out.timezone_id, out.timezone_id);

    let birth_date = FfiCalendarDate { year: 1990, month: 5, day: 15 };
    let target_date = FfiCalendarDate { year: 2026, month: 5, day: 15 };
    let prof = fortune_calculate_annual_profection(FfiProfectionRequest {
        birth_date,
        target_date,
        natal_ascendant: 15.0,
        natal_planets: vec![FfiBodyPositionInput { name: "Sun".to_string(), longitude: 50.0 }],
    })
    .expect("stateless profection ffi failed");
    assert_eq!((prof.target_age, prof.profected_house), (36, 1));

    let sa = fortune_calculate_solar_arc(FfiSolarArcRequest {
        birth_date,
        target_date,
        natal_planets: vec![FfiBodyPositionInput { name: "Sun".to_string(), longitude: 54.0 }],
    })
    .expect("stateless solar arc ffi failed");
    assert!(sa.arc_degrees > 30.0);
}

fn pred_req(
    hour: Option<i32>,
    minute: Option<i32>,
    house_system: Option<FfiWesternHouseSystem>,
) -> FfiPredictiveSuiteRequest {
    FfiPredictiveSuiteRequest {
        target_year: 2026,
        target_month: 5,
        target_day: 15,
        target_hour: hour,
        target_minute: minute,
        house_system,
    }
}

#[test]
fn test_client_ffi_typed_profile_and_selective_markdown() {
    let client = FortuneClient::new(":memory:".to_string()).expect("client init failed");
    let profile = create_sample_ffi_profile(&client, "홍길동", true);

    assert_eq!(client.get_profile(profile.id.clone()).unwrap().unwrap().name, "홍길동");
    assert_eq!(client.list_profiles(Some("길동".to_string())).unwrap().len(), 1);
    assert_eq!(client.calculate_profile_chart(profile.id.clone()).unwrap().western.planets.len(), 7);

    let pred = client
        .calculate_profile_predictive_suite(
            profile.id.clone(),
            pred_req(Some(12), Some(0), Some(FfiWesternHouseSystem::Regiomontanus)),
        )
        .unwrap();
    assert!(pred.solar_return.is_some());

    let custom_out = client
        .calculate_profile_with_options(
            profile.id.clone(),
            FfiCalculationOptions {
                western_house_system: Some(FfiWesternHouseSystem::WholeSign),
                western_tradition: Some(FfiWesternTradition::Medieval),
                node_mode: Some(FfiNodeMode::Mean),
                ayanamsha: Some(FfiSiderealAyanamsha::FaganBradley),
                dasha_year_type: Some(FfiDashaYearType::Savana360),
                karaka_scheme: Some(FfiVedicKarakaScheme::Eight),
                zi_hour_mode: Some(FfiZiHourMode::MidnightAt00),
                apply_equation_of_time: Some(true),
            },
        )
        .unwrap();
    assert_eq!(custom_out.western.house_system, FfiWesternHouseSystem::WholeSign);
    assert_eq!(custom_out.western.tradition, FfiWesternTradition::Medieval);
    assert_eq!(custom_out.vedic.ayanamsha_name, "Fagan-Bradley");
    assert_eq!(custom_out.vedic.chara_karakas.len(), 8);

    let saju_sel = client
        .export_profile_saju_markdown_selective(
            profile.id.clone(),
            FfiSajuMarkdownOptions { include_meta: true, include_pillars: true, include_daeun: false },
        )
        .unwrap();
    assert!(saju_sel.contains("사주팔자") && !saju_sel.contains("10년 주기 대운 흐름"));
    assert!(client.delete_profile(profile.id).unwrap());
}

#[test]
fn test_client_ffi_typed_horary_bundle_and_v1_backup() {
    let client = FortuneClient::new(":memory:".to_string()).expect("client init failed");
    let profile = create_sample_ffi_profile(&client, "의뢰인", false);
    let horary = client
        .create_horary(FfiCreateHoraryParams {
            title: "이직 문의".to_string(),
            category: "career".to_string(),
            question_text: "이직 가능?".to_string(),
            query_year: 2026, query_month: 9, query_day: 21, query_hour: 16, query_minute: 0, query_second: 0.0,
            latitude: 37.5665, longitude: 126.9780, timezone_id: None,
            querent_profile_id: Some(profile.id.clone()), result_notes: None,
        })
        .unwrap();

    let bundle = client.calculate_horary_detail_bundle(horary.id.clone(), None).unwrap();
    assert!(bundle.western_markdown.contains("Western Tropical"));
    assert!(bundle.prashna_markdown.contains("Prashna Lagna"));

    let backup_json = client.export_backup_json().unwrap();
    assert!(backup_json.contains("\"app\": \"fortune-note\""));
    let preview = fortune_validate_backup_json(backup_json.clone()).unwrap();
    assert_eq!((preview.version, preview.profile_count, preview.horary_count), (1, 1, 1));
    assert!(matches!(
        fortune_validate_backup_json(r#"{"version":1}"#.to_string()),
        Err(FortuneBackendFfiError::ValidationError { ref detail }) if detail == "Missing backup app identifier"
    ));
    assert!(matches!(
        fortune_validate_backup_json(r#"{"app":"other-notes"}"#.to_string()),
        Err(FortuneBackendFfiError::ValidationError { ref detail })
            if detail == "Not a fortune-note backup payload (app: other-notes)"
    ));
    assert!(matches!(
        fortune_validate_backup_json(
            r#"{"app":"fortune-note","version":2,"profiles":[{"future_v2_only":true}]}"#.to_string()
        ),
        Err(FortuneBackendFfiError::ValidationError { ref detail })
            if detail.starts_with("Unsupported backup schema version: v2")
    ));
    let summary = client.import_backup_json(backup_json, true).unwrap();
    assert_eq!((summary.imported_profiles, summary.imported_horary), (1, 1));
    assert!(client.delete_horary(horary.id).unwrap());
}

#[test]
fn test_client_ffi_dasha_year_types() {
    let client = FortuneClient::new(":memory:".to_string()).expect("client init failed");
    let profile = create_sample_ffi_profile(&client, "다샤검증", true);

    let span_for = |year_type: FfiDashaYearType| {
        let out = client
            .calculate_profile_with_options(
                profile.id.clone(),
                FfiCalculationOptions {
                    dasha_year_type: Some(year_type),
                    ..FfiCalculationOptions::default()
                },
            )
            .unwrap();
        let d = &out.vedic.vimshottari_dashas[1];
        d.end_jd - d.start_jd
    };

    let savana = span_for(FfiDashaYearType::Savana360);
    let solar = span_for(FfiDashaYearType::Solar3652425);
    let julian = span_for(FfiDashaYearType::Julian36525);
    let sidereal = span_for(FfiDashaYearType::Sidereal36525636);

    assert!(savana < solar && solar < julian && julian < sidereal);
    assert!(((savana / julian) - (360.0 / 365.25)).abs() < 1e-9);
    assert!(((solar / julian) - (365.2425 / 365.25)).abs() < 1e-9);
    assert!(((sidereal / julian) - (365.256_363_004 / 365.25)).abs() < 1e-9);
}

#[test]
fn test_ffi_validation_solar_arc_contacts_progressed_houses_and_local_dasha() {
    let valid_d = FfiCalendarDate { year: 2024, month: 5, day: 15 };
    let bad_feb29 = FfiCalendarDate { year: 2025, month: 2, day: 29 };
    assert!(fortune_calculate_annual_profection(FfiProfectionRequest {
        birth_date: valid_d, target_date: bad_feb29, natal_ascendant: 15.0, natal_planets: vec![],
    }).is_err());
    assert!(fortune_calculate_annual_profection(FfiProfectionRequest {
        birth_date: valid_d, target_date: valid_d, natal_ascendant: f64::NAN, natal_planets: vec![],
    }).is_err());

    let sa = fortune_calculate_solar_arc(FfiSolarArcRequest {
        birth_date: FfiCalendarDate { year: 1990, month: 5, day: 15 },
        target_date: FfiCalendarDate { year: 2026, month: 5, day: 15 },
        natal_planets: vec![
            FfiBodyPositionInput { name: "Sun".to_string(), longitude: 54.0 },
            FfiBodyPositionInput { name: "Venus".to_string(), longitude: 88.5 },
        ],
    })
    .expect("stateless solar arc must succeed");
    assert!(!sa.contacts.is_empty(), "stateless solar arc must populate aspect contacts");

    let client = FortuneClient::new(":memory:".to_string()).unwrap();
    let early_kst = client
        .create_profile(FfiCreateProfileParams {
            name: "새벽출생".to_string(), gender: "female".to_string(),
            birth_year: 1995, birth_month: 10, birth_day: 25,
            birth_hour: 2, birth_minute: 30, birth_second: 0.0,
            latitude: 37.5665, longitude: 126.9780,
            timezone_id: Some("Asia/Seoul".to_string()), notes: None,
        })
        .unwrap();

    let vedic = client.calculate_profile_vedic(early_kst.id.clone()).unwrap();
    assert_eq!(vedic.vedic.vimshottari_dashas[0].start_date_formatted, "1995.10.25");

    assert!(client.calculate_profile_predictive_suite(early_kst.id.clone(), pred_req(Some(25), Some(0), None)).is_err());

    let pred = client
        .calculate_profile_predictive_suite(early_kst.id, pred_req(Some(18), Some(30), Some(FfiWesternHouseSystem::WholeSign)))
        .unwrap();
    let houses: Vec<i32> = pred.secondary_progression.unwrap().planets.iter().map(|p| p.house_number).collect();
    assert!(houses.iter().all(|&h| (1..=12).contains(&h)));
    assert!(houses.iter().any(|&h| h != 1));
}
