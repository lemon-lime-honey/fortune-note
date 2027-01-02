use fortune_core::ephemeris::EphemerisError;
use vedaksha::astro::sidereal::{true_ayanamsha_value, Ayanamsha};
use vedaksha::ephem::analytical::AnalyticalProvider;
use vedaksha::ephem::bodies::Body;
use vedaksha::ephem::coordinates::apparent_position;
use vedaksha::math::angle::normalize_degrees;

use super::{wrap_diff, AstronomicalEvent, EventCategory, MundaneRelevance, RASHI_NAMES};

pub fn solve_newton_raphson<F>(
    mut approx_jd: f64,
    max_iter: usize,
    tol_deg: f64,
    mut eval: F,
) -> Result<(f64, f64, usize), EphemerisError>
where
    F: FnMut(f64) -> Result<(f64, f64), EphemerisError>,
{
    let mut last_residual = f64::MAX;
    for iter in 1..=max_iter {
        let (residual, rate) = eval(approx_jd)?;
        last_residual = residual.abs();
        if last_residual < tol_deg {
            return Ok((approx_jd, residual, iter));
        }
        let effective_rate = if rate.abs() < 1e-6 {
            if rate >= 0.0 { 1e-6 } else { -1e-6 }
        } else {
            rate
        };
        approx_jd += residual / effective_rate;
    }
    Ok((approx_jd, last_residual, max_iter))
}

fn body_lon_and_speed(body: Body, jd: f64) -> Result<(f64, f64), EphemerisError> {
    let pos = apparent_position(&AnalyticalProvider, body, jd)
        .map_err(|e| EphemerisError::BodyCalculationFailed(format!("{body:?}"), format!("{e:?}")))?;
    Ok((normalize_degrees(pos.ecliptic.longitude.to_degrees()), pos.longitude_speed))
}

pub fn find_tropical_solar_ingress(
    target_lon: f64,
    approx_jd: f64,
) -> Result<(f64, f64, usize), EphemerisError> {
    let target = normalize_degrees(target_lon);
    solve_newton_raphson(approx_jd, 15, 1e-7, |jd| {
        let (current_lon, spd) = body_lon_and_speed(Body::Sun, jd)?;
        Ok((wrap_diff(target - current_lon), spd.max(0.9)))
    })
}

pub fn find_sidereal_surya_sankranti(
    target_sidereal_lon: f64,
    approx_jd: f64,
) -> Result<(f64, f64, usize), EphemerisError> {
    let target = normalize_degrees(target_sidereal_lon);
    solve_newton_raphson(approx_jd, 15, 1e-7, |jd| {
        let (trop_lon, spd) = body_lon_and_speed(Body::Sun, jd)?;
        let aya = true_ayanamsha_value(Ayanamsha::IndianOfficial, jd);
        let sid_lon = normalize_degrees(trop_lon - aya);
        Ok((wrap_diff(target - sid_lon), spd.max(0.9)))
    })
}

pub fn find_lunation(approx_jd: f64, is_full_moon: bool) -> Result<(f64, f64, usize), EphemerisError> {
    solve_newton_raphson(approx_jd, 15, 1e-7, |jd| {
        let (sun_lon, sun_spd) = body_lon_and_speed(Body::Sun, jd)?;
        let (moon_lon, moon_spd) = body_lon_and_speed(Body::Moon, jd)?;
        let residual = if is_full_moon {
            let diff = wrap_diff(moon_lon - sun_lon);
            if diff >= 0.0 { 180.0 - diff } else { -180.0 - diff }
        } else {
            wrap_diff(sun_lon - moon_lon)
        };
        Ok((residual, moon_spd - sun_spd))
    })
}

pub fn find_station(body: Body, approx_jd: f64) -> Result<(f64, f64, usize), EphemerisError> {
    let h = 0.01;
    solve_newton_raphson(approx_jd, 20, 1e-6, |jd| {
        let (_, speed_curr) = body_lon_and_speed(body, jd)?;
        let (_, speed_plus) = body_lon_and_speed(body, jd + h)?;
        let (_, speed_minus) = body_lon_and_speed(body, jd - h)?;
        let accel = (speed_plus - speed_minus) / (2.0 * h);
        Ok((-speed_curr, accel))
    })
}

fn collect_tropical_ingresses(
    start_jd: f64,
    end_jd: f64,
    start_sun_trop: f64,
    events: &mut Vec<AstronomicalEvent>,
) {
    let cardinal_points = [
        ("Tropical Vernal Equinox (춘분 0° Aries)", 0.0),
        ("Tropical Summer Solstice (하지 90° Cancer)", 90.0),
        ("Tropical Autumnal Equinox (추분 180° Libra)", 180.0),
        ("Tropical Winter Solstice (동지 270° Capricorn)", 270.0),
    ];
    for (name, target_deg) in cardinal_points {
        let approx_jd = start_jd + normalize_degrees(target_deg - start_sun_trop) / 0.9856;
        if approx_jd >= start_jd - 5.0
            && approx_jd <= end_jd + 5.0
            && let Ok((jd, res, iters)) = find_tropical_solar_ingress(target_deg, approx_jd)
            && (start_jd..=end_jd).contains(&jd)
        {
            events.push(AstronomicalEvent {
                category: EventCategory::TropicalSolarIngress,
                relevance: MundaneRelevance::Reference,
                name: name.to_string(),
                jd_ut1: jd,
                residual: res,
                iterations: iters,
                note: Some("Tropical Seasonal Reference Marker".to_string()),
            });
        }
    }
}

fn collect_sidereal_sankrantis(
    start_jd: f64,
    end_jd: f64,
    start_sun_trop: f64,
    events: &mut Vec<AstronomicalEvent>,
) {
    let start_aya = true_ayanamsha_value(Ayanamsha::IndianOfficial, start_jd);
    let start_sun_sid = normalize_degrees(start_sun_trop - start_aya);
    let mut next_rashi_idx = ((start_sun_sid / 30.0).floor() as usize + 1) % 12;
    let mut current_jd = start_jd;

    while current_jd <= end_jd + 35.0 {
        let target_sid_deg = (next_rashi_idx as f64) * 30.0;
        let (trop_now, _) = body_lon_and_speed(Body::Sun, current_jd).unwrap();
        let aya_now = true_ayanamsha_value(Ayanamsha::IndianOfficial, current_jd);
        let sid_now = normalize_degrees(trop_now - aya_now);
        let approx_jd = current_jd + normalize_degrees(target_sid_deg - sid_now) / 0.9856;

        let Ok((jd, res, iters)) = find_sidereal_surya_sankranti(target_sid_deg, approx_jd) else {
            break;
        };
        if (start_jd..=end_jd).contains(&jd) {
            let rashi = RASHI_NAMES[next_rashi_idx];
            let is_mesha = next_rashi_idx == 0;
            let suffix = if is_mesha { " [★ VEDIC NEW YEAR / 메샤 산크란티]" } else { "" };
            let note = if is_mesha { "Core Mundane Year Marker" } else { "Mundane Solar Month Marker" };
            events.push(AstronomicalEvent {
                category: EventCategory::SiderealSuryaSankranti,
                relevance: MundaneRelevance::Primary,
                name: format!("Surya {rashi} Sankranti (Sun enters sidereal {rashi}){suffix}"),
                jd_ut1: jd,
                residual: res,
                iterations: iters,
                note: Some(note.to_string()),
            });
        }
        current_jd = jd + 25.0;
        next_rashi_idx = (next_rashi_idx + 1) % 12;
    }
}

fn classify_lunation_metadata(jd: f64, is_full_moon: bool) -> (EventCategory, MundaneRelevance, String, String) {
    let (sun_lon, _) = body_lon_and_speed(Body::Sun, jd).unwrap();
    let (node_lon, _) = body_lon_and_speed(Body::TrueNode, jd).unwrap();
    let node_dist = wrap_diff(sun_lon - node_lon).abs();
    let limit = if is_full_moon { 12.5 } else { 18.5 };
    let is_eclipse = node_dist < limit || (node_dist - 180.0).abs() < limit;

    match (is_full_moon, is_eclipse) {
        (false, true) => (
            EventCategory::NewMoon,
            MundaneRelevance::Primary,
            "New Moon (삭) [SOLAR ECLIPSE / 일식]".to_string(),
            "Major Mundane Syzygy (Solar Eclipse)".to_string(),
        ),
        (false, false) => (
            EventCategory::NewMoon,
            MundaneRelevance::Secondary,
            "New Moon (삭)".to_string(),
            "Monthly Lunation Syzygy".to_string(),
        ),
        (true, true) => (
            EventCategory::FullMoon,
            MundaneRelevance::Primary,
            "Full Moon (망) [LUNAR ECLIPSE / 월식]".to_string(),
            "Major Mundane Syzygy (Lunar Eclipse)".to_string(),
        ),
        (true, false) => (
            EventCategory::FullMoon,
            MundaneRelevance::Secondary,
            "Full Moon (망)".to_string(),
            "Monthly Opposition Syzygy".to_string(),
        ),
    }
}

fn collect_lunation_series(
    start_jd: f64,
    end_jd: f64,
    first_approx: f64,
    is_full_moon: bool,
    events: &mut Vec<AstronomicalEvent>,
) {
    const SYNODIC_MONTH: f64 = 29.530589;
    let mut approx = first_approx;
    while approx <= end_jd + 5.0 {
        if let Ok((jd, res, iters)) = find_lunation(approx, is_full_moon) {
            if (start_jd..=end_jd).contains(&jd) {
                let (category, relevance, name, note) = classify_lunation_metadata(jd, is_full_moon);
                events.push(AstronomicalEvent {
                    category,
                    relevance,
                    name,
                    jd_ut1: jd,
                    residual: res,
                    iterations: iters,
                    note: Some(note),
                });
            }
            approx = jd + SYNODIC_MONTH;
        } else {
            approx += SYNODIC_MONTH;
        }
    }
}

fn collect_planetary_stations(start_jd: f64, end_jd: f64, events: &mut Vec<AstronomicalEvent>) {
    let bodies = [
        ("Mercury", Body::Mercury),
        ("Mars", Body::Mars),
        ("Jupiter", Body::Jupiter),
        ("Saturn", Body::Saturn),
    ];
    let bracket_step = 2.0;

    for (name, body) in bodies {
        let mut t = start_jd;
        let (_, mut prev_speed) = body_lon_and_speed(body, t).unwrap();
        while t < end_jd {
            let next_t = (t + bracket_step).min(end_jd);
            let (_, next_speed) = body_lon_and_speed(body, next_t).unwrap();
            let sign_flipped =
                (prev_speed < 0.0 && next_speed >= 0.0) || (prev_speed > 0.0 && next_speed <= 0.0);
            if sign_flipped
                && let Ok((jd, res, iters)) = find_station(body, t + bracket_step * 0.5)
                && (start_jd..=end_jd).contains(&jd)
            {
                let dir_label = if prev_speed > 0.0 {
                    "Retrograde (역행 개시 정체)"
                } else {
                    "Direct (순행 전환 정체)"
                };
                events.push(AstronomicalEvent {
                    category: EventCategory::PlanetaryStation,
                    relevance: MundaneRelevance::Primary,
                    name: format!("{name} Stationary {dir_label}"),
                    jd_ut1: jd,
                    residual: res,
                    iterations: iters,
                    note: Some("Planetary Motion Direction Shift".to_string()),
                });
            }
            prev_speed = next_speed;
            t = next_t;
        }
    }
}

pub fn find_astronomical_events(start_jd: f64, end_jd: f64) -> Vec<AstronomicalEvent> {
    let mut events = Vec::new();
    let (start_sun_trop, _) = body_lon_and_speed(Body::Sun, start_jd).unwrap();
    let (start_moon_trop, _) = body_lon_and_speed(Body::Moon, start_jd).unwrap();

    collect_tropical_ingresses(start_jd, end_jd, start_sun_trop, &mut events);
    collect_sidereal_sankrantis(start_jd, end_jd, start_sun_trop, &mut events);

    let init_diff = normalize_degrees(start_moon_trop - start_sun_trop);
    let first_nm = start_jd + (360.0 - init_diff) / 12.19;
    let fm_gap = if init_diff < 180.0 { 180.0 - init_diff } else { 540.0 - init_diff };
    let first_fm = start_jd + fm_gap / 12.19;

    collect_lunation_series(start_jd, end_jd, first_nm, false, &mut events);
    collect_lunation_series(start_jd, end_jd, first_fm, true, &mut events);
    collect_planetary_stations(start_jd, end_jd, &mut events);

    events.sort_by(|a, b| a.jd_ut1.partial_cmp(&b.jd_ut1).unwrap());
    events
}
