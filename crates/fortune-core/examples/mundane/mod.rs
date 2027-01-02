pub mod exporters;
pub mod features;
pub mod solver;

use serde::Serialize;
use vedaksha::ephem::julian::jd_to_calendar;
use vedaksha::math::angle::normalize_degrees;

pub const DEFAULT_LAT: f64 = 37.5665;
pub const DEFAULT_LON: f64 = 126.9780;

pub const RASHI_NAMES: [&str; 12] = [
    "Mesha", "Vrishabha", "Mithuna", "Karka", "Simha", "Kanya",
    "Tula", "Vrishchika", "Dhanu", "Makara", "Kumbha", "Meena",
];

pub fn wrap_diff(diff: f64) -> f64 {
    let d = normalize_degrees(diff);
    if d >= 180.0 { d - 360.0 } else { d }
}

pub fn angular_distance(deg1: f64, deg2: f64) -> f64 {
    let diff = (deg1 - deg2).abs() % 360.0;
    if diff > 180.0 { 360.0 - diff } else { diff }
}

pub fn normalize_placement_display(sign_idx: u8, deg: f64) -> (u8, f64) {
    let rounded_deg = (deg * 10.0).round() / 10.0;
    if rounded_deg >= 30.0 {
        ((sign_idx + 1) % 12, 0.0)
    } else {
        (sign_idx, rounded_deg)
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize)]
pub enum MundaneRelevance {
    Primary,
    Secondary,
    Reference,
}

impl MundaneRelevance {
    pub fn as_str(&self) -> &'static str {
        match self {
            Self::Primary => "PRIMARY",
            Self::Secondary => "SECONDARY",
            Self::Reference => "REFERENCE",
        }
    }
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize)]
pub enum EventCategory {
    TropicalSolarIngress,
    SiderealSuryaSankranti,
    NewMoon,
    FullMoon,
    PlanetaryStation,
}

impl EventCategory {
    pub fn as_str(&self) -> &'static str {
        match self {
            Self::TropicalSolarIngress => "TROPICAL INGRESS",
            Self::SiderealSuryaSankranti => "SIDEREAL SANKRANTI",
            Self::NewMoon => "NEW MOON",
            Self::FullMoon => "FULL MOON",
            Self::PlanetaryStation => "PLANETARY STATION",
        }
    }

    pub fn id_prefix(&self) -> &'static str {
        match self {
            Self::TropicalSolarIngress => "trop_ingress",
            Self::SiderealSuryaSankranti => "sankranti",
            Self::NewMoon => "new_moon",
            Self::FullMoon => "full_moon",
            Self::PlanetaryStation => "station",
        }
    }
}

#[derive(Debug, Clone)]
pub struct AstronomicalEvent {
    pub category: EventCategory,
    pub relevance: MundaneRelevance,
    pub name: String,
    pub jd_ut1: f64,
    pub residual: f64,
    pub iterations: usize,
    pub note: Option<String>,
}

#[derive(Debug, Clone, Serialize)]
pub struct ExportedPlanet {
    pub name: String,
    pub sign: String,
    pub sign_index: u8,
    pub sign_degree: f64,
    pub abs_longitude: f64,
    pub house: u8,
    pub nakshatra: String,
    pub nakshatra_pada: u8,
    pub is_retrograde: bool,
    pub is_combust: bool,
}

#[derive(Debug, Clone, Serialize)]
pub struct ConjunctionSignal {
    pub body1: String,
    pub body2: String,
    pub distance_deg: f64,
    pub orb_tier: String,
}

#[derive(Debug, Clone, Serialize)]
pub struct StelliumSignal {
    pub sign: String,
    pub count: usize,
    pub bodies: Vec<String>,
}

#[derive(Debug, Clone, Serialize)]
pub struct EventSignals {
    pub event_type_score: u32,
    pub station_score: u32,
    pub eclipse_score: u32,
    pub aspect_score: u32,
    pub concentration_score: u32,
    pub combust_score: u32,
    pub total_priority_score: u32,
    pub priority_tier: String,
    pub dominant_sign: String,
    pub dominant_sign_count: usize,
    pub dominant_house: u8,
    pub dominant_house_count: usize,
    pub stelliums: Vec<StelliumSignal>,
    pub conjunctions: Vec<ConjunctionSignal>,
    pub oppositions: Vec<String>,
    pub combust_planets: Vec<String>,
}

#[derive(Debug, Clone, Serialize)]
pub struct ExportedChart {
    pub location_name: String,
    pub latitude: f64,
    pub longitude: f64,
    pub ayanamsha_deg: f64,
    pub lagna_sign: String,
    pub lagna_sign_index: u8,
    pub lagna_degree: f64,
    pub planets: Vec<ExportedPlanet>,
}

#[derive(Debug, Clone, Serialize)]
pub struct ExportedEvent {
    pub id: String,
    pub category: String,
    pub relevance: String,
    pub name: String,
    pub utc_moment: String,
    pub local_moment: String,
    pub julian_day_ut1: f64,
    pub solver_residual: f64,
    pub solver_iterations: usize,
    pub note: Option<String>,
    pub chart: ExportedChart,
    pub signals: EventSignals,
}

#[derive(Debug, Clone, Serialize)]
pub struct MundaneExportPayload {
    pub engine: String,
    pub start_date: String,
    pub end_date: String,
    pub location_name: String,
    pub latitude: f64,
    pub longitude: f64,
    pub total_events: usize,
    pub events: Vec<ExportedEvent>,
}

#[derive(Debug, Clone)]
pub struct ResolvedUtcTime {
    pub year: i32,
    pub month: u32,
    pub day: u32,
    pub hour: u32,
    pub minute: u32,
    pub second: f64,
}

impl ResolvedUtcTime {
    pub fn from_jd(jd: f64) -> Self {
        let (year, month, day_frac) = jd_to_calendar(jd);
        let day = day_frac.floor() as u32;
        let total_seconds = (day_frac - f64::from(day)) * 86400.0;
        let hour = (total_seconds / 3600.0).floor() as u32;
        let rem_sec = total_seconds - f64::from(hour) * 3600.0;
        let minute = (rem_sec / 60.0).floor() as u32;
        let second = rem_sec - f64::from(minute) * 60.0;
        Self { year, month, day, hour, minute, second }
    }

    pub fn to_utc_string(&self) -> String {
        format!(
            "{:04}-{:02}-{:02} {:02}:{:02}:{:05.2} UTC",
            self.year, self.month, self.day, self.hour, self.minute, self.second
        )
    }

    pub fn to_kst_string(&self) -> String {
        let total_secs = f64::from(self.hour) * 3600.0
            + f64::from(self.minute) * 60.0
            + self.second
            + 9.0 * 3600.0;
        let mut d = self.day + (total_secs / 86400.0).floor() as u32;
        let mut m = self.month;
        let mut y = self.year;
        let max_d = match m {
            2 => 28,
            4 | 6 | 9 | 11 => 30,
            _ => 31,
        };
        if d > max_d {
            d -= max_d;
            m += 1;
        }
        if m > 12 {
            m = 1;
            y += 1;
        }
        let kst_sec = total_secs % 86400.0;
        let kh = (kst_sec / 3600.0).floor() as u32;
        let rem = kst_sec - f64::from(kh) * 3600.0;
        let km = (rem / 60.0).floor() as u32;
        let ks = (rem - f64::from(km) * 60.0).round() as u32;
        format!("{y:04}-{m:02}-{d:02} {kh:02}:{km:02}:{ks:02} KST")
    }

    pub fn to_compact_id(&self, prefix: &str) -> String {
        format!(
            "{prefix}_{:04}{:02}{:02}_{:02}{:02}",
            self.year, self.month, self.day, self.hour, self.minute
        )
    }
}
