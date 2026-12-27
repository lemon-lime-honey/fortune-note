use std::collections::HashMap;
use vedaksha::vedic::graha::Graha;

use super::dignity::{arudha_sign_lord, compute_classical_vedic_combustion, compute_vedic_dignity};
use super::*;
use crate::celestial::{CalendarDateTime, GeoCoordinate};
use crate::ephemeris::compute_ephemeris;

const SAME_SIGN_NODE_VARGAS: [VargaDivision; 9] = [
    VargaDivision::D2,
    VargaDivision::D6,
    VargaDivision::D8,
    VargaDivision::D16,
    VargaDivision::D20,
    VargaDivision::D24,
    VargaDivision::D30,
    VargaDivision::D40,
    VargaDivision::D45,
];

#[test]
fn test_vedic_chart_generation() {
    let ephem = compute_ephemeris(
        CalendarDateTime::new(2024, 3, 20, 12, 0, 0.0),
        GeoCoordinate::new(28.6139, 77.2090),
    )
    .expect("ephem should succeed");
    let chart = calculate_vedic(&ephem, 28.6139);

    assert_eq!(chart.vargas.len(), 19);
    for div in VargaDivision::ALL {
        let v_chart = chart.vargas.get(&div).expect("varga must exist");
        assert_eq!(v_chart.placements.len(), 9);
        for pl in &v_chart.placements {
            assert!(
                (0.0..30.0).contains(&pl.sign_degree),
                "{:?} {} sign_degree out of [0, 30): {}",
                div,
                pl.planet_name,
                pl.sign_degree
            );
            let d1_planet = chart.planets.iter().find(|p| p.name == pl.planet_name).unwrap();
            assert_eq!(pl.is_retrograde, d1_planet.is_retrograde);
        }
        let rahu = v_chart.placements.iter().find(|p| p.planet_name == "Rahu").unwrap();
        let ketu = v_chart.placements.iter().find(|p| p.planet_name == "Ketu").unwrap();
        if SAME_SIGN_NODE_VARGAS.contains(&div) {
            assert_eq!(rahu.sign_index, ketu.sign_index, "BPHS Ch. 6 requires Rahu & Ketu in same sign in {:?}", div);
        } else {
            assert_eq!(
                (rahu.sign_index + 6) % 12,
                ketu.sign_index,
                "BPHS Ch. 6 requires Rahu & Ketu opposite (+6) in {:?}",
                div
            );
        }
    }

    assert_eq!(chart.planets.len(), 9);
    assert_eq!(chart.chara_karakas.len(), 7);
    assert!(chart.drishti.iter().all(|d| d.from_planet != "Ketu"));
    assert_eq!(chart.arudha_padas.len(), 12);
    assert_eq!(chart.ashtakavarga.total_bindus, 337);
    assert_eq!(chart.vimshottari_dashas.len(), 9);
    assert!(chart.vimshottari_dashas.iter().all(|d| d.sub_periods.len() == 9));
}

#[test]
fn test_bphs_varga_invariants_boundaries_and_reversed_degrees() {
    for step in 0..720 {
        let rahu_lon = f64::from(step) * 0.5;
        let ketu_lon = (rahu_lon + 180.0) % 360.0;
        for div in VargaDivision::ALL {
            let (r_sign, r_deg) = calculate_varga_sign_and_degree(rahu_lon, div);
            let (k_sign, k_deg) = calculate_varga_sign_and_degree(ketu_lon, div);
            assert!((0.0..30.0).contains(&r_deg));
            assert!((0.0..30.0).contains(&k_deg));
            if div == VargaDivision::D30 {
                assert!(!matches!(r_sign, 3 | 4), "D30 must never yield Cancer (3) or Leo (4)");
                assert!(!matches!(k_sign, 3 | 4), "D30 must never yield Cancer (3) or Leo (4)");
            }
            if SAME_SIGN_NODE_VARGAS.contains(&div) {
                assert_eq!(r_sign, k_sign, "Mismatch for {:?} at rahu_lon={}", div, rahu_lon);
            } else {
                assert_eq!((r_sign + 6) % 12, k_sign, "Mismatch for {:?} at rahu_lon={}", div, rahu_lon);
            }
        }
    }

    // D30 BPHS Ch. 6 Venus parity: Odd 25..30° -> Libra (6), Even 0..5° -> Taurus (1).
    assert_eq!(calculate_varga_sign(27.0, VargaDivision::D30), 6);
    assert_eq!(calculate_varga_sign(32.0, VargaDivision::D30), 1);

    // Sub-1e-9 boundary safety: 4.999_999_999_5° is still inside [0°, 5°), NOT snapped to 5°.
    let (d30_just_below_5, deg_below_5) = calculate_varga_sign_and_degree(4.999_999_999_5, VargaDivision::D30);
    assert_eq!(d30_just_below_5, 0);
    assert!(deg_below_5 > 29.999_99 && deg_below_5 < 30.0);

    // Exact boundaries [0, 30) and 360° wraparound.
    let (wrap_sign, wrap_deg) = calculate_varga_sign_and_degree(360.0 - 1e-13, VargaDivision::D1);
    assert_eq!(wrap_sign, 0);
    assert_eq!(wrap_deg, 0.0);
    let (end_sign, end_deg) = calculate_varga_sign_and_degree(359.999_999, VargaDivision::D9);
    assert_eq!(end_sign, 11);
    assert!((0.0..30.0).contains(&end_deg));

    // Reversed even-sign degrees in D2 and D30:
    // Odd Aries 5° in D2 -> Leo (4), 10°; Even Taurus 35° (5° in sign) in D2 -> Cancer (3), 20°.
    let (d2_odd_s, d2_odd_d) = calculate_varga_sign_and_degree(5.0, VargaDivision::D2);
    let (d2_even_s, d2_even_d) = calculate_varga_sign_and_degree(35.0, VargaDivision::D2);
    assert_eq!(d2_odd_s, 4);
    assert!((d2_odd_d - 10.0).abs() < 1e-9);
    assert_eq!(d2_even_s, 3);
    assert!((d2_even_d - 20.0).abs() < 1e-9);

    // Even Taurus 31° (1° into 0..5° Venus segment) in D30 -> Taurus (1), 30 - (1/5)*30 = 24°.
    let (d30_even_s, d30_even_d) = calculate_varga_sign_and_degree(31.0, VargaDivision::D30);
    assert_eq!(d30_even_s, 1);
    assert!((d30_even_d - 24.0).abs() < 1e-9);
}

#[test]
fn test_varga_calculations_accuracy() {
    let cases: [(f64, VargaDivision, u8); 34] = [
        (15.5, VargaDivision::D1, 0),
        (7.5, VargaDivision::D2, 4), (20.0, VargaDivision::D2, 3), (35.0, VargaDivision::D2, 3), (50.0, VargaDivision::D2, 4),
        (5.0, VargaDivision::D3, 0), (15.0, VargaDivision::D3, 4), (25.0, VargaDivision::D3, 8),
        (2.0, VargaDivision::D4, 0), (8.0, VargaDivision::D4, 3), (38.0, VargaDivision::D4, 4),
        (2.0, VargaDivision::D6, 0), (32.0, VargaDivision::D6, 6),
        (2.0, VargaDivision::D7, 0), (32.0, VargaDivision::D7, 7),
        (1.0, VargaDivision::D8, 0), (31.0, VargaDivision::D8, 8), (61.0, VargaDivision::D8, 4),
        (1.0, VargaDivision::D9, 0), (31.0, VargaDivision::D9, 9), (10.0, VargaDivision::D9, 3), (20.0, VargaDivision::D9, 6),
        (31.0, VargaDivision::D10, 9), (61.0, VargaDivision::D11, 10), (31.0, VargaDivision::D12, 1),
        (31.0, VargaDivision::D16, 4), (31.0, VargaDivision::D20, 8),
        (0.5, VargaDivision::D24, 4), (30.5, VargaDivision::D24, 3), (59.5, VargaDivision::D24, 2),
        (30.5, VargaDivision::D27, 3), (2.5, VargaDivision::D30, 0), (38.0, VargaDivision::D30, 5), (0.7, VargaDivision::D60, 1),
    ];
    for (lon, div, expected_sign) in cases {
        assert_eq!(calculate_varga_sign(lon, div), expected_sign, "Mismatch at lon={} {:?}", lon, div);
    }
    let (d9_sign, d9_deg) = calculate_varga_sign_and_degree(10.0, VargaDivision::D9);
    assert_eq!(d9_sign, 3);
    assert!(d9_deg.abs() < 1e-6);
}

#[test]
fn test_panchanga_vara_and_dignities() {
    let empty_signs = HashMap::new();
    assert_eq!(compute_vedic_dignity(Graha::Ketu, 8, 10.0, &empty_signs), VedicDignity::Exalted);
    assert_eq!(compute_vedic_dignity(Graha::Ketu, 7, 10.0, &empty_signs), VedicDignity::OwnSign);

    let mut signs = HashMap::new();
    signs.insert(Graha::Mars, 0);
    signs.insert(Graha::Ketu, 2);
    let mut lons = HashMap::new();
    lons.insert(Graha::Mars, 15.0);
    lons.insert(Graha::Ketu, 60.0);
    assert_eq!(arudha_sign_lord(7, &signs, &lons), Graha::Mars);

    assert_eq!(compute_classical_vedic_combustion(Graha::Mars, 20.0, 10.0, true), CombustionState::None);
    assert_eq!(compute_classical_vedic_combustion(Graha::Mars, 20.0, 10.0, false), CombustionState::Combust);
    assert_eq!(compute_classical_vedic_combustion(Graha::Venus, 15.0, 10.0, false), CombustionState::CombustUnimpaired);
    assert_eq!(compute_classical_vedic_combustion(Graha::Saturn, 22.0, 10.0, false), CombustionState::CombustUnimpaired);

    let seoul = GeoCoordinate::new(37.5665, 126.9780);
    let ephem_predawn = compute_ephemeris(CalendarDateTime::new(2024, 3, 19, 19, 0, 0.0), seoul).unwrap();
    let predawn = calculate_vedic(&ephem_predawn, seoul.latitude);
    assert_eq!((predawn.panchanga.vara_name.as_str(), predawn.panchanga.vara_lord.as_str()), ("Mangalavara (Tuesday)", "Mars"));

    let ephem_morning = compute_ephemeris(CalendarDateTime::new(2024, 3, 19, 22, 30, 0.0), seoul).unwrap();
    let morning = calculate_vedic(&ephem_morning, seoul.latitude);
    assert_eq!((morning.panchanga.vara_name.as_str(), morning.panchanga.vara_lord.as_str()), ("Budhavara (Wednesday)", "Mercury"));

    let savana = calculate_vedic_with_options(
        &ephem_morning,
        seoul.latitude,
        VedicOptions {
            dasha_year_type: DashaYearType::Savana360,
            karaka_scheme: VedicKarakaScheme::Eight,
        },
    );
    assert_eq!(savana.chara_karakas.len(), 8);
    let default_span = morning.vimshottari_dashas[1].end_jd - morning.vimshottari_dashas[1].start_jd;
    let savana_span = savana.vimshottari_dashas[1].end_jd - savana.vimshottari_dashas[1].start_jd;
    assert!(((savana_span / default_span) - (360.0 / 365.2425)).abs() < 1e-9);
}

#[test]
fn test_dasha_year_types_match_exact_day_lengths() {
    let seoul = GeoCoordinate::new(37.5665, 126.9780);
    let ephem = compute_ephemeris(CalendarDateTime::new(2024, 3, 19, 22, 30, 0.0), seoul).unwrap();
    let default_chart = calculate_vedic(&ephem, seoul.latitude);

    let variants = [
        (DashaYearType::Solar365_2425, 365.2425),
        (DashaYearType::Julian365_25, 365.25),
        (DashaYearType::Sidereal365_25636, 365.256_363_004),
        (DashaYearType::Savana360, 360.0),
    ];

    for (year_type, expected_days) in variants {
        let chart = calculate_vedic_with_options(
            &ephem,
            seoul.latitude,
            VedicOptions { dasha_year_type: year_type, karaka_scheme: VedicKarakaScheme::Seven },
        );
        let dashas = &chart.vimshottari_dashas;
        let notional_start = dashas[0].sub_periods[0].start_jd;
        let total_cycle_days = dashas[8].end_jd - notional_start;
        assert!(
            (total_cycle_days - 120.0 * expected_days).abs() < 1e-8,
            "{:?} total cycle = {}, expected {}",
            year_type,
            total_cycle_days,
            120.0 * expected_days
        );
        assert!((dashas[0].start_jd - ephem.jd_ut1).abs() < 1e-12);
        assert!(notional_start <= ephem.jd_ut1);
        for pair in dashas.windows(2) {
            assert!((pair[0].end_jd - pair[1].start_jd).abs() < 1e-12);
        }
        if year_type == DashaYearType::Solar365_2425 {
            assert!((default_chart.vimshottari_dashas[8].end_jd - dashas[8].end_jd).abs() < 1e-12);
        }
    }
}
