use super::*;
use crate::ephemeris::{EphemerisOptions, NodeMode};

const SAMPLE_PLANETS: [(&str, f64); 9] = [
    ("Sun", 280.0),
    ("Moon", 45.0),
    ("Mercury", 270.0),
    ("Venus", 310.0),
    ("Mars", 15.0),
    ("Jupiter", 195.0),
    ("Saturn", 120.0),
    ("Rahu", 190.0),
    ("Ketu", 10.0),
];

fn sample_natal_context(birth_dt: CalendarDateTime) -> NatalPredictiveContext<'static> {
    NatalPredictiveContext {
        birth_dt,
        location: GeoCoordinate::new(37.5665, 126.9780),
        timezone_id: Some("Asia/Seoul"),
        ascendant: 180.0,
        midheaven: 90.0,
        planets: &SAMPLE_PLANETS,
        true_obliquity_deg: Some(23.44),
    }
}

#[test]
fn test_predictive_suite() {
    let natal = sample_natal_context(CalendarDateTime::new(1990, 5, 15, 14, 30, 0.0));
    let target = PredictiveTarget {
        date: CalendarDate::new(2026, 5, 15),
        hour: Some(14),
        minute: Some(30),
        house_system: Some(HouseSystem::Regiomontanus),
    };
    let suite = calculate_predictive_suite(&natal, target);

    assert_eq!(suite.age, 36);
    assert_eq!(suite.profection.profected_house, 1);
    assert!(suite.solar_arc.arc_degrees > 30.0);
    assert!(suite.solar_return.is_some());
    assert!(!suite.primary_directions.is_empty());

    for c in &suite.solar_arc.contacts {
        assert!(!c.moving_body.starts_with("Dir "), "Unexpected prefix: {}", c.moving_body);
        assert!(!c.natal_body.starts_with("Nat "), "Unexpected prefix: {}", c.natal_body);
    }
    if let Some(ref sec) = suite.secondary_progression {
        for c in &sec.contacts {
            assert!(!c.moving_body.starts_with("Prog "), "Unexpected prefix: {}", c.moving_body);
            assert!(!c.natal_body.starts_with("Nat "), "Unexpected prefix: {}", c.natal_body);
        }
    }
    let sun_returns: Vec<_> = suite
        .planetary_returns
        .iter()
        .filter(|r| r.return_body == "Sun")
        .collect();
    assert_eq!(sun_returns.len(), 1);
    assert!(
        (sun_returns[0].exact_jd_ut1 - suite.solar_return.as_ref().unwrap().exact_jd_ut1).abs()
            < 1e-9
    );
}

#[test]
fn test_node_mode_propagates_into_predictive_transits() {
    assert_eq!(
        body_from_name_with_mode("North Node", NodeMode::True),
        Some(vedaksha::ephem::bodies::Body::TrueNode)
    );
    assert_eq!(
        body_from_name_with_mode("North Node", NodeMode::Mean),
        Some(vedaksha::ephem::bodies::Body::MeanNode)
    );
    let mean_opts = EphemerisOptions {
        node_mode: NodeMode::Mean,
        ..EphemerisOptions::default()
    };
    let res = calculate_transits_with_options(
        CalendarDateTime::new(2026, 5, 15, 12, 0, 0.0),
        GeoCoordinate::new(37.5665, 126.9780),
        &SAMPLE_PLANETS,
        Some("Asia/Seoul"),
        mean_opts,
    );
    assert!(res.is_ok());
}

#[test]
fn test_annual_profection_birthday_boundary() {
    let natal_planets = [("Sun", 50.0), ("Moon", 120.0)];
    let birth = CalendarDate::new(1990, 5, 15);
    let prof_before =
        calculate_annual_profection(birth, CalendarDate::new(2026, 5, 14), 15.0, &natal_planets);
    assert_eq!((prof_before.target_age, prof_before.profected_house), (35, 12));
    let prof_on =
        calculate_annual_profection(birth, CalendarDate::new(2026, 5, 15), 15.0, &natal_planets);
    assert_eq!((prof_on.target_age, prof_on.profected_house), (36, 1));
}

#[test]
fn test_true_solar_arc_calculation() {
    let natal_planets = [("Sun", 54.32), ("Moon", 120.0), ("Venus", 80.0)];
    let (arc, directed) = calculate_solar_arc(1990, 5, 15, 2026, 5, 15, &natal_planets);
    assert!(arc > 34.0 && arc < 37.0);
    let dir_sun = directed.iter().find(|p| p.name == "Sun").unwrap();
    assert!((dir_sun.directed_longitude - (54.32 + arc).rem_euclid(360.0)).abs() < 1e-4);
}

#[test]
fn test_transits_reject_invalid_timezone() {
    let res = calculate_transits_with_tz(
        CalendarDateTime::new(2026, 5, 15, 12, 0, 0.0),
        GeoCoordinate::new(37.5665, 126.9780),
        &SAMPLE_PLANETS,
        Some("Invalid/Timezone_Name"),
    );
    assert!(res.is_err(), "Invalid timezone must error instead of silently using UTC");
}

#[test]
fn test_equatorial_and_ascensional_difference() {
    let (ra90, dec90) = ecliptic_to_equatorial(90.0, MEAN_OBLIQUITY_J2000_DEG);
    assert!((ra90 - 90.0).abs() < 1e-5);
    assert!((dec90 - MEAN_OBLIQUITY_J2000_DEG).abs() < 1e-5);
    assert!(ascensional_difference(20.0, 0.0).abs() < 1e-5);
    let ad_seoul = ascensional_difference(MEAN_OBLIQUITY_J2000_DEG, 37.5665);
    assert!(ad_seoul > 15.0 && ad_seoul < 25.0);
}

#[test]
fn test_planetary_return_and_transit_search() {
    let returns = calculate_planetary_return(&PlanetaryReturnRequest {
        birth_dt: CalendarDateTime::new(1990, 5, 15, 14, 30, 0.0),
        location: GeoCoordinate::new(37.5665, 126.9780),
        timezone_id: Some("Asia/Seoul"),
        target_year: 2026,
        return_body_name: "Sun",
        house_system: None,
        aspect_max_orb: Some(2.0),
    })
    .expect("Solar return calculation should succeed");
    assert_eq!(returns.len(), 1);
    assert!(returns[0]
        .natal_aspects
        .iter()
        .any(|a| a.return_point == "Sun" && a.natal_point == "Sun" && a.orb < 0.01));

    let query = TransitSearchQuery {
        start_year: 2026,
        start_month: 1,
        start_day: 1,
        end_year: 2026,
        end_month: 6,
        end_day: 30,
        moving_bodies: Some(vec!["Jupiter".to_string(), "Mars".to_string()]),
        natal_targets: Some(vec!["Sun".to_string(), "MC".to_string()]),
        aspect_types: Some(vec!["Conjunction".to_string(), "Trine".to_string()]),
    };
    let hits = find_transit_events(&query, &[("Sun", 45.0), ("MC", 120.0)])
        .expect("Search should succeed");
    assert!(!hits.is_empty());
    assert!(matches_natal_target("IC", "Cusp 4"));
    assert!(matches_natal_target("DSC", "Cusp 7"));
}

#[test]
fn test_primary_directions_window_pre_birth_and_leap_day() {
    let natal = sample_natal_context(CalendarDateTime::new(2000, 2, 29, 12, 0, 0.0));
    let target_for = |y, m, d, sys| PredictiveTarget {
        date: CalendarDate::new(y, m, d),
        hour: Some(12),
        minute: Some(0),
        house_system: sys,
    };

    let suite = calculate_predictive_suite(&natal, target_for(2025, 3, 1, Some(HouseSystem::Regiomontanus)));
    assert_eq!(suite.age, 25);
    assert!(suite.secondary_progression.as_ref().unwrap().house_cusps.is_some());
    assert!(!suite.primary_directions.is_empty());
    for d in &suite.primary_directions {
        assert!(
            (d.realization_age - 25.0).abs() <= PRIMARY_DIRECTION_AGE_WINDOW_YEARS + 1e-9,
            "Direction realization_age {} outside ±{} window around 25",
            d.realization_age,
            PRIMARY_DIRECTION_AGE_WINDOW_YEARS
        );
    }

    let feb28 = calculate_predictive_suite(&natal, target_for(2025, 2, 28, Some(HouseSystem::WholeSign)));
    assert_eq!(feb28.age, 24);
    assert!((feb28.secondary_progression.unwrap().elapsed_tropical_years - 25.0).abs() < 1e-6);

    let pre_birth = calculate_predictive_suite(&natal, target_for(1999, 8, 15, None));
    assert_eq!(pre_birth.age, 0);
    assert_eq!(pre_birth.solar_arc.arc_degrees, 0.0);
    assert_eq!(pre_birth.secondary_progression.unwrap().elapsed_tropical_years, 0.0);
}
