use super::*;
use crate::celestial::{CalendarDateTime, GeoCoordinate};
use crate::ephemeris::compute_ephemeris;

const SEOUL: GeoCoordinate = GeoCoordinate::new(37.5665, 126.9780);

fn chart_for(
    dt: CalendarDateTime,
    loc: GeoCoordinate,
    system: WesternHouseSystem,
    is_male: bool,
) -> WesternChart {
    let ephem = compute_ephemeris(dt, loc).expect("ephem should succeed");
    calculate_western(&ephem, loc.latitude, system, is_male)
}

fn assert_basic_western_shape(chart: &WesternChart) {
    assert_eq!(chart.house_cusps.len(), 12);
    assert_eq!(chart.planets.len(), 7);
    assert_eq!(chart.nodes.len(), 2);
}

#[test]
fn test_western_chart_generation_and_high_latitude() {
    let chart = chart_for(
        CalendarDateTime::new(2024, 3, 20, 12, 0, 0.0),
        GeoCoordinate::new(51.5074, -0.1278),
        WesternHouseSystem::Regiomontanus,
        true,
    );
    assert_basic_western_shape(&chart);

    let trad = chart.traditional.as_ref().expect("Traditional data must exist");
    assert_eq!(trad.planet_dignities.len(), 7);
    assert_eq!(trad.cusp_dignities.len(), 12);
    assert!(!trad.fixed_stars.is_empty());
    assert!(!trad.arabic_parts.is_empty());
    assert!(!trad.fixed_star_conjunctions.iter().any(|c| c.body_name == "Immum Coeli"));

    let polar = chart_for(
        CalendarDateTime::new(2024, 6, 21, 12, 0, 0.0),
        GeoCoordinate::new(70.0, 25.0),
        WesternHouseSystem::Regiomontanus,
        true,
    );
    assert_basic_western_shape(&polar);
}

#[test]
fn test_medieval_precision_and_marriage_gender_branch() {
    let j2000 = CalendarDateTime::new(2000, 1, 1, 3, 0, 0.0);
    let male = chart_for(j2000, SEOUL, WesternHouseSystem::Regiomontanus, true);
    let female = chart_for(j2000, SEOUL, WesternHouseSystem::Regiomontanus, false);

    assert!(male.hellenistic.is_none());
    let trad = male.traditional.as_ref().expect("traditional data should exist");
    assert_eq!(trad.planetary_hours.day_ruler, "Saturn");
    assert!(trad.planetary_hours.is_day_hour);
    assert_eq!(trad.moon_condition.lunar_phase_name, "Waning Crescent");
    let san = trad.prenatal_syzygy.as_ref().expect("SAN should exist");
    assert_eq!(san.syzygy_type, "Full Moon");
    assert!(san.exact_datetime_utc.starts_with("1999-12-22"));
    assert!(trad.arabic_parts.len() >= 10);
    assert_eq!(trad.fixed_stars.len(), 31);

    let male_m = trad.arabic_parts.iter().find(|p| p.name == "Part of Marriage").unwrap();
    let female_m = female.traditional.as_ref().unwrap().arabic_parts
        .iter().find(|p| p.name == "Part of Marriage").unwrap();
    assert_ne!(male_m.longitude, female_m.longitude);
    let sym = (male_m.longitude + female_m.longitude - 2.0 * male.ascendant).rem_euclid(360.0);
    assert!(sym.abs() < 1e-6 || (360.0 - sym).abs() < 1e-6);
}

#[test]
fn test_hellenistic_whole_sign_and_day_sect() {
    let oslo = chart_for(
        CalendarDateTime::new(1990, 1, 1, 5, 0, 0.0),
        GeoCoordinate::new(60.0, 10.0),
        WesternHouseSystem::WholeSign,
        true,
    );
    assert!(oslo.traditional.is_none());
    let h = oslo.hellenistic.as_ref().expect("Hellenistic data must exist");
    assert_eq!((h.planet_conditions.len(), h.angles.ascendant_sign, h.angles.midheaven_house), (7, 7, 12));
    assert!(!h.angles.is_mc_in_10th);

    let solstice = chart_for(
        CalendarDateTime::new(2024, 6, 20, 21, 0, 0.0),
        SEOUL,
        WesternHouseSystem::WholeSign,
        true,
    );
    let sh = solstice.hellenistic.expect("Hellenistic data must exist");
    let sun = solstice.planets.iter().find(|p| p.name == "Sun").unwrap();
    let moon = solstice.planets.iter().find(|p| p.name == "Moon").unwrap();
    assert_eq!(sun.house_number, 1);

    let p_fortune = sh.lots.iter().find(|l| l.name == "Part of Fortune").unwrap();
    let p_spirit = sh.lots.iter().find(|l| l.name == "Part of Spirit").unwrap();
    assert!((p_fortune.longitude - (solstice.ascendant + moon.longitude - sun.longitude).rem_euclid(360.0)).abs() < 1e-6);
    assert!((p_spirit.longitude - (solstice.ascendant + sun.longitude - moon.longitude).rem_euclid(360.0)).abs() < 1e-6);
}
