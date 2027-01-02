//! Shared astronomical constants, value objects, and spherical/calendar math.
//!
//! Single source of truth for Julian Day calendar conversions, equatorial transforms,
//! sunrise horizon geometry, and Western body name normalization across all engines.

use serde::{Deserialize, Serialize};
use vedaksha::ephem::julian::{calendar_to_jd, jd_to_calendar as vedaksha_jd_to_calendar};

/// Mean obliquity of the ecliptic at J2000.0 (degrees).
pub const MEAN_OBLIQUITY_J2000_DEG: f64 = 23.439_291_1;

/// Classical Naibod mean solar diurnal arc key (59' 08" per tropical year, degrees).
pub const NAIBOD_DAILY_RATE_DEG: f64 = 59.0 / 60.0 + 8.0 / 3600.0;

/// Mean tropical year length in ephemeris days.
pub const TROPICAL_YEAR_DAYS: f64 = 365.242_198_78;

/// Mean Gregorian calendar year length in days (400-year cycle average).
pub const GREGORIAN_YEAR_DAYS: f64 = 365.2425;

/// Standard Julian year length in ephemeris days.
pub const JULIAN_YEAR_DAYS: f64 = 365.25;

/// Sidereal solar year length at J2000.0 in ephemeris days (IAU).
pub const SIDEREAL_YEAR_DAYS: f64 = 365.256_363_004;

/// Classical Savana year length in days (12 × 30 days).
pub const SAVANA_YEAR_DAYS: f64 = 360.0;

/// Mean sidereal diurnal rotation of the horizon/meridian (degrees per day).
pub const DIURNAL_ROTATION_DEG_PER_DAY: f64 = 360.9856;

/// Standard solar upper-limb altitude at astronomical sunrise/sunset (-50 arcminutes).
pub const SUNRISE_ALTITUDE_DEG: f64 = -0.833_333_3;

/// Canonical 12 tropical zodiac sign names (0 = Aries .. 11 = Pisces).
pub const ZODIAC_SIGNS: [&str; 12] = [
    "Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo",
    "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces",
];

/// Normalize an ecliptic longitude to `(sign_index, sign_degree)` in `0..=11` and `[0.0, 30.0)`.
#[inline]
pub fn longitude_to_sign_and_degree(longitude_deg: f64) -> (u8, f64) {
    let mut norm = longitude_deg.rem_euclid(360.0);
    if (360.0 - norm) < 1e-12 {
        norm = 0.0;
    }
    let sign_index = ((norm / 30.0).floor() as u8) % 12;
    let raw_deg = norm - (f64::from(sign_index) * 30.0);
    let sign_degree = if raw_deg.abs() < 1e-12 {
        0.0
    } else {
        raw_deg.clamp(0.0, 30.0 - 1e-12)
    };
    (sign_index, sign_degree)
}

/// Half-open sign boundary epsilon (`1e-12°`) and upper bound (`30.0 - 1e-12`).
pub const SIGN_BOUNDARY_EPSILON_DEG: f64 = 1e-12;
pub const MAX_HALF_OPEN_SIGN_DEGREE: f64 = 30.0 - SIGN_BOUNDARY_EPSILON_DEG;

/// Clamp an intra-sign degree into the half-open interval `[0.0, 30.0)`.
#[inline]
pub fn clamp_half_open_sign_degree(deg: f64) -> f64 {
    if deg.abs() < SIGN_BOUNDARY_EPSILON_DEG {
        0.0
    } else if deg >= 30.0 - SIGN_BOUNDARY_EPSILON_DEG {
        MAX_HALF_OPEN_SIGN_DEGREE
    } else {
        deg.clamp(0.0, MAX_HALF_OPEN_SIGN_DEGREE)
    }
}

/// Compute 1-indexed Whole-Sign house/Bhava (`1..=12`) of `target_sign` counted forward from `ref_sign`.
#[inline]
pub const fn whole_sign_house_from(ref_sign: u8, target_sign: u8) -> u8 {
    ((target_sign % 12 + 12 - (ref_sign % 12)) % 12) + 1
}

/// Calendar date (year, month, day).
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub struct CalendarDate {
    pub year: i32,
    pub month: u32,
    pub day: u32,
}

impl CalendarDate {
    pub const fn new(year: i32, month: u32, day: u32) -> Self {
        Self { year, month, day }
    }

    pub fn to_julian_day(self) -> f64 {
        calendar_to_jd(self.year, self.month, self.day as f64)
    }
}

/// Calendar date and clock time with fractional seconds.
#[derive(Debug, Clone, Copy, PartialEq, Serialize, Deserialize)]
pub struct CalendarDateTime {
    pub year: i32,
    pub month: u32,
    pub day: u32,
    pub hour: u32,
    pub minute: u32,
    pub second: f64,
}

impl CalendarDateTime {
    pub const fn new(year: i32, month: u32, day: u32, hour: u32, minute: u32, second: f64) -> Self {
        Self { year, month, day, hour, minute, second }
    }

    pub const fn from_date(date: CalendarDate) -> Self {
        Self {
            year: date.year,
            month: date.month,
            day: date.day,
            hour: 0,
            minute: 0,
            second: 0.0,
        }
    }

    pub const fn date(self) -> CalendarDate {
        CalendarDate { year: self.year, month: self.month, day: self.day }
    }

    pub fn to_julian_day(self) -> f64 {
        let day_fraction = self.day as f64
            + (self.hour as f64 + (self.minute as f64 + self.second / 60.0) / 60.0) / 24.0;
        calendar_to_jd(self.year, self.month, day_fraction)
    }
}

/// Geographic observer coordinates in decimal degrees.
#[derive(Debug, Clone, Copy, PartialEq, Serialize, Deserialize)]
pub struct GeoCoordinate {
    pub latitude: f64,
    pub longitude: f64,
}

impl GeoCoordinate {
    pub const fn new(latitude: f64, longitude: f64) -> Self {
        Self { latitude, longitude }
    }
}

/// Solar horizon geometry for sunrise/sunset, planetary hours, and Vedic Suryodaya Vara.
#[derive(Debug, Clone, Copy, PartialEq)]
pub struct SolarHorizonState {
    pub hour_angle_deg: f64,
    pub semi_diurnal_deg: f64,
    pub is_polar_day: bool,
    pub is_polar_night: bool,
    pub local_noon_jd: f64,
}

impl SolarHorizonState {
    /// Return `-1` when the instant precedes local astronomical sunrise on a non-polar day, else `0`.
    #[inline]
    pub fn sunrise_day_shift(self) -> i64 {
        if !self.is_polar_day && !self.is_polar_night && self.hour_angle_deg < -self.semi_diurnal_deg {
            -1
        } else {
            0
        }
    }

    /// Compute 0-based weekday (`0 = Sunday .. 6 = Saturday`) bounded by astronomical sunrise (Suryodaya).
    #[inline]
    pub fn sunrise_weekday_sun0(self, solar_date_offset_days: f64) -> u8 {
        let local_civil_noon_jd = self.local_noon_jd + solar_date_offset_days;
        let civil_weekday = ((local_civil_noon_jd + 1.5).floor() as i64).rem_euclid(7);
        (civil_weekday + self.sunrise_day_shift()).rem_euclid(7) as u8
    }
}

/// Convert ecliptic longitude (at ecliptic latitude = 0) to equatorial coordinates (RA, Dec) in degrees.
pub fn ecliptic_to_equatorial(longitude_deg: f64, obliquity_deg: f64) -> (f64, f64) {
    let l_rad = longitude_deg.to_radians();
    let eps_rad = obliquity_deg.to_radians();

    let sin_delta = eps_rad.sin() * l_rad.sin();
    let delta_deg = sin_delta.clamp(-1.0, 1.0).asin().to_degrees();

    let alpha_rad = (eps_rad.cos() * l_rad.sin()).atan2(l_rad.cos());
    let alpha_deg = alpha_rad.to_degrees().rem_euclid(360.0);

    (alpha_deg, delta_deg)
}

/// Compute local solar hour angle, semi-diurnal arc (with -50' refraction), polar flags, and local solar noon JD.
pub fn compute_solar_horizon_state(
    sun_tropical_lon: f64,
    obliquity_deg: f64,
    latitude_deg: f64,
    ramc_deg: f64,
    jd_ut1: f64,
) -> SolarHorizonState {
    let (alpha_deg, delta_deg) = ecliptic_to_equatorial(sun_tropical_lon, obliquity_deg);
    let lat_rad = latitude_deg.to_radians();
    let dec_rad = delta_deg.to_radians();
    let h0_rad = SUNRISE_ALTITUDE_DEG.to_radians();

    let denom = lat_rad.cos() * dec_rad.cos();
    let cos_h0 = if denom > 1e-7 {
        (h0_rad.sin() - lat_rad.sin() * dec_rad.sin()) / denom
    } else {
        0.0
    };

    let (semi_diurnal_deg, is_polar_day, is_polar_night) = if cos_h0 < -1.0 {
        (180.0, true, false)
    } else if cos_h0 > 1.0 {
        (0.0, false, true)
    } else {
        (cos_h0.clamp(-1.0, 1.0).acos().to_degrees(), false, false)
    };

    let mut hour_angle_deg = (ramc_deg - alpha_deg).rem_euclid(360.0);
    if hour_angle_deg > 180.0 {
        hour_angle_deg -= 360.0;
    }

    let local_noon_jd = jd_ut1 - (hour_angle_deg / 360.0);

    SolarHorizonState {
        hour_angle_deg,
        semi_diurnal_deg,
        is_polar_day,
        is_polar_night,
        local_noon_jd,
    }
}

/// Convert Julian Day to Gregorian/Julian calendar date and time (UTC) via `vedaksha`.
pub fn jd_to_calendar(jd: f64) -> CalendarDateTime {
    let (year, month, day_frac) = vedaksha_jd_to_calendar(jd);
    let day_floor = day_frac.floor();
    let day = day_floor.max(1.0) as u32;
    let day_sec = ((day_frac - day_floor) * 86_400.0).clamp(0.0, 86_399.999_999);
    let hour = (day_sec / 3600.0).floor() as u32 % 24;
    let rem_sec = day_sec - (hour as f64 * 3600.0);
    let minute = (rem_sec / 60.0).floor() as u32 % 60;
    let second = (rem_sec - (minute as f64 * 60.0)).max(0.0);

    CalendarDateTime::new(year, month, day, hour, minute, second)
}

/// Format Julian Day as `YYYY-MM-DD`.
pub fn format_jd_date(jd: f64) -> String {
    let dt = jd_to_calendar(jd);
    format!("{:04}-{:02}-{:02}", dt.year, dt.month, dt.day)
}

/// Format Julian Day as `YYYY-MM-DD HH:MM:SS UTC` (rounded to nearest second).
pub fn format_jd_utc_seconds(jd: f64) -> String {
    let dt = jd_to_calendar(jd + 0.5 / 86_400.0);
    format!(
        "{:04}-{:02}-{:02} {:02}:{:02}:{:02} UTC",
        dt.year,
        dt.month,
        dt.day,
        dt.hour,
        dt.minute,
        dt.second.floor() as u32
    )
}

/// Compute completed age and the year of the most recent birthday on or before `target`.
/// When `target` precedes or equals `birth`, returns `(0, birth.year)`.
pub fn completed_age(birth: CalendarDate, target: CalendarDate) -> (u32, i32) {
    if (target.year, target.month, target.day) <= (birth.year, birth.month, birth.day) {
        return (0, birth.year);
    }
    let had_birthday = (target.month, target.day) >= (birth.month, birth.day);
    let raw_years = i64::from(target.year) - i64::from(birth.year) - i64::from(!had_birthday);
    let age = raw_years.clamp(0, i64::from(u32::MAX)) as u32;
    let last_bday_year = if had_birthday {
        target.year
    } else {
        target.year.saturating_sub(1)
    };
    (age, last_bday_year)
}

/// Round an intra-sign degree (`[0.0, 30.0)`) to 2 decimal places without rolling over to `30.00°`.
#[inline]
pub fn clamp_sign_degree_2dp(sign_degree: f64) -> f64 {
    ((sign_degree * 100.0).round() / 100.0).clamp(0.0, 29.99)
}

/// Clamp `(year, month, day)` to a valid Gregorian calendar date (e.g., `2025-02-29` -> `2025-02-28`).
pub fn clamp_calendar_day(year: i32, month: u32, day: u32) -> CalendarDate {
    let clamped_month = month.clamp(1, 12);
    let y64 = i64::from(year);
    let is_leap = (y64.rem_euclid(4) == 0 && y64.rem_euclid(100) != 0) || y64.rem_euclid(400) == 0;
    let max_day = match clamped_month {
        2 => {
            if is_leap {
                29
            } else {
                28
            }
        }
        4 | 6 | 9 | 11 => 30,
        _ => 31,
    };
    CalendarDate::new(year, clamped_month, day.clamp(1, max_day))
}

/// Format an ecliptic longitude as `"<ZodiacSign> DD°MM'SS\""` without premature sign rollover.
pub fn format_longitude_dms(longitude_deg: f64) -> String {
    let (sign_idx, sign_deg) = longitude_to_sign_and_degree(longitude_deg);
    let rem_sec = ((sign_deg * 3600.0).round() as u32).min(30 * 3600 - 1);
    let d = rem_sec / 3600;
    let m = (rem_sec % 3600) / 60;
    let s = rem_sec % 60;
    format!("{} {:02}°{:02}'{:02}\"", ZODIAC_SIGNS[sign_idx as usize], d, m, s)
}

/// Format an ecliptic longitude as `"<ZodiacSign> DD°MM'"` without premature sign rollover.
pub fn format_longitude_dm(longitude_deg: f64) -> String {
    let (sign_idx, sign_deg) = longitude_to_sign_and_degree(longitude_deg);
    let rem_min = ((sign_deg * 60.0).round() as u32).min(30 * 60 - 1);
    format!("{} {:02}°{:02}'", ZODIAC_SIGNS[sign_idx as usize], rem_min / 60, rem_min % 60)
}

/// Normalize Vedic lunar node names (`Rahu`/`Ketu`) to canonical Western names.
pub fn normalize_western_body_name(name: &str) -> String {
    match name {
        "Rahu" => "North Node".to_string(),
        "Ketu" => "South Node".to_string(),
        other => other.to_string(),
    }
}

/// Match an ephemeris body name against a user/API body name (including node aliases).
pub fn matches_western_body(body_name: &str, query: &str) -> bool {
    body_name.eq_ignore_ascii_case(query)
        || (body_name == "Rahu" && query.eq_ignore_ascii_case("North Node"))
        || (body_name == "Ketu" && query.eq_ignore_ascii_case("South Node"))
        || (body_name == "North Node" && query.eq_ignore_ascii_case("Rahu"))
        || (body_name == "South Node" && query.eq_ignore_ascii_case("Ketu"))
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_cusp_ingress_never_rolls_into_next_sign_prematurely() {
        assert_eq!(format_longitude_dm(29.996), "Aries 29°59'");
        assert_eq!(format_longitude_dm(30.0), "Taurus 00°00'");
        assert_eq!(format_longitude_dm(359.996), "Pisces 29°59'");
        assert_eq!(format_longitude_dm(14.996), "Aries 15°00'");

        assert_eq!(format_longitude_dms(29.99999), "Aries 29°59'59\"");
        assert_eq!(format_longitude_dms(30.0), "Taurus 00°00'00\"");
        assert_eq!(format_longitude_dms(359.99999), "Pisces 29°59'59\"");
        assert_eq!(clamp_sign_degree_2dp(29.996), 29.99);
        assert_eq!(clamp_sign_degree_2dp(12.345), 12.35);
    }

    #[test]
    fn test_clamp_calendar_day_handles_leap_years() {
        assert_eq!(clamp_calendar_day(2024, 2, 29), CalendarDate::new(2024, 2, 29));
        assert_eq!(clamp_calendar_day(2025, 2, 29), CalendarDate::new(2025, 2, 28));
        assert_eq!(clamp_calendar_day(1900, 2, 29), CalendarDate::new(1900, 2, 28));
        assert_eq!(clamp_calendar_day(2000, 2, 29), CalendarDate::new(2000, 2, 29));
    }

    #[test]
    fn test_completed_age_overflow_and_pre_birth_safety() {
        let birth = CalendarDate::new(2000, 5, 15);
        assert_eq!(completed_age(birth, CalendarDate::new(1999, 8, 20)), (0, 2000));
        assert_eq!(completed_age(birth, CalendarDate::new(2000, 5, 15)), (0, 2000));
        assert_eq!(completed_age(birth, CalendarDate::new(2000, 12, 1)), (0, 2000));
        assert_eq!(completed_age(birth, CalendarDate::new(2001, 5, 14)), (0, 2000));
        assert_eq!(completed_age(birth, CalendarDate::new(2001, 5, 15)), (1, 2001));

        let min_birth = CalendarDate::new(i32::MIN, 6, 15);
        let max_target = CalendarDate::new(i32::MAX, 6, 15);
        assert_eq!(completed_age(min_birth, max_target), (u32::MAX, i32::MAX));
        assert_eq!(completed_age(max_target, min_birth), (0, i32::MAX));
    }
}
