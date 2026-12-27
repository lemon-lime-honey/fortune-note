//! Typed UniFFI Records for Vedic Sidereal charts, Shodashavarga, Panchanga, and Vimshottari Dashas.

use std::collections::HashMap;
use fortune_core::celestial::jd_to_calendar;
use fortune_core::{
    BhinnaAshtakavargaRow, DashaPeriodInfo, VargaChart, VargaDivision, VargaPlacement,
    VedicArudhaPada, VedicAshtakavarga, VedicCalculationOutput, VedicChart, VedicDrishtiInfo,
    VedicKarakaInfo, VedicPanchanga, VedicPlanet,
};

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiVedicPlanet {
    pub name: String,
    pub sidereal_longitude: f64,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub nakshatra_name: String,
    pub nakshatra_pada: i32,
    pub is_retrograde: bool,
    pub latitude: f64,
    pub house: i32,
    pub dignity: String,
    pub combustion: String,
}

impl From<VedicPlanet> for FfiVedicPlanet {
    fn from(p: VedicPlanet) -> Self {
        Self {
            name: p.name,
            sidereal_longitude: p.sidereal_longitude,
            sign_index: i32::from(p.sign_index),
            sign_degree: p.sign_degree,
            nakshatra_name: p.nakshatra_name,
            nakshatra_pada: i32::from(p.nakshatra_pada),
            is_retrograde: p.is_retrograde,
            latitude: p.latitude,
            house: i32::from(p.house),
            dignity: p.dignity.as_str().to_string(),
            combustion: p.combustion.as_str().to_string(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiVedicKaraka {
    pub karaka: String,
    pub planet: String,
    pub effective_degree: f64,
}

impl From<VedicKarakaInfo> for FfiVedicKaraka {
    fn from(k: VedicKarakaInfo) -> Self {
        Self { karaka: k.karaka, planet: k.planet, effective_degree: k.effective_degree }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiVedicDrishti {
    pub from_planet: String,
    pub from_sign: i32,
    pub from_house: i32,
    pub aspect_offset: i32,
    pub target_sign: i32,
    pub target_house: i32,
    pub aspected_planets: Vec<String>,
}

impl From<VedicDrishtiInfo> for FfiVedicDrishti {
    fn from(d: VedicDrishtiInfo) -> Self {
        Self {
            from_planet: d.from_planet,
            from_sign: i32::from(d.from_sign),
            from_house: i32::from(d.from_house),
            aspect_offset: i32::from(d.aspect_offset),
            target_sign: i32::from(d.target_sign),
            target_house: i32::from(d.target_house),
            aspected_planets: d.aspected_planets,
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiVedicArudhaPada {
    pub bhava: i32,
    pub code: String,
    pub name: String,
    pub sign_index: i32,
    pub sign_name: String,
    pub house_from_lagna: i32,
}

impl From<VedicArudhaPada> for FfiVedicArudhaPada {
    fn from(a: VedicArudhaPada) -> Self {
        Self {
            bhava: i32::from(a.bhava),
            code: a.code,
            name: a.name,
            sign_index: i32::from(a.sign_index),
            sign_name: a.sign_name,
            house_from_lagna: i32::from(a.house_from_lagna),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiBhinnaAshtakavargaRow {
    pub planet: String,
    pub bindus: Vec<i32>,
    pub total: i32,
}

impl From<BhinnaAshtakavargaRow> for FfiBhinnaAshtakavargaRow {
    fn from(r: BhinnaAshtakavargaRow) -> Self {
        Self {
            planet: r.planet,
            bindus: r.bindus.into_iter().map(i32::from).collect(),
            total: i32::from(r.total),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiVedicAshtakavarga {
    pub bhinna: Vec<FfiBhinnaAshtakavargaRow>,
    pub sarva: Vec<i32>,
    pub total_bindus: i32,
}

impl From<VedicAshtakavarga> for FfiVedicAshtakavarga {
    fn from(a: VedicAshtakavarga) -> Self {
        Self {
            bhinna: a.bhinna.into_iter().map(Into::into).collect(),
            sarva: a.sarva.into_iter().map(i32::from).collect(),
            total_bindus: i32::from(a.total_bindus),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiVedicPanchanga {
    pub tithi_name: String,
    pub tithi_number: i32,
    pub paksha: String,
    pub vara_name: String,
    pub vara_lord: String,
    pub nakshatra_name: String,
    pub nakshatra_pada: i32,
    pub nakshatra_lord: String,
    pub yoga_name: String,
    pub karana_name: String,
}

impl From<VedicPanchanga> for FfiVedicPanchanga {
    fn from(p: VedicPanchanga) -> Self {
        Self {
            tithi_name: p.tithi_name,
            tithi_number: i32::from(p.tithi_number),
            paksha: p.paksha,
            vara_name: p.vara_name,
            vara_lord: p.vara_lord,
            nakshatra_name: p.nakshatra_name,
            nakshatra_pada: i32::from(p.nakshatra_pada),
            nakshatra_lord: p.nakshatra_lord,
            yoga_name: p.yoga_name,
            karana_name: p.karana_name,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiVargaPlacement {
    pub planet_name: String,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub house: i32,
    pub is_retrograde: bool,
}

impl From<VargaPlacement> for FfiVargaPlacement {
    fn from(v: VargaPlacement) -> Self {
        Self {
            planet_name: v.planet_name,
            sign_index: i32::from(v.sign_index),
            sign_degree: v.sign_degree,
            house: i32::from(v.house),
            is_retrograde: v.is_retrograde,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiVargaChart {
    pub division: String,
    pub lagna_sign: i32,
    pub placements: Vec<FfiVargaPlacement>,
}

pub(crate) fn varga_code(div: VargaDivision) -> String {
    format!("{:?}", div)
}

impl From<VargaChart> for FfiVargaChart {
    fn from(c: VargaChart) -> Self {
        Self {
            division: varga_code(c.division),
            lagna_sign: i32::from(c.lagna_sign),
            placements: c.placements.into_iter().map(Into::into).collect(),
        }
    }
}

pub(crate) fn format_jd_dot_date(jd: f64) -> String {
    let dt = jd_to_calendar(jd);
    format!("{:04}.{:02}.{:02}", dt.year, dt.month, dt.day)
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiAntardashaPeriod {
    pub lord: String,
    pub start_jd: f64,
    pub end_jd: f64,
    pub start_date_formatted: String,
    pub end_date_formatted: String,
}

impl From<DashaPeriodInfo> for FfiAntardashaPeriod {
    fn from(d: DashaPeriodInfo) -> Self {
        let (start_date_formatted, end_date_formatted) =
            (format_jd_dot_date(d.start_jd), format_jd_dot_date(d.end_jd));
        Self {
            lord: d.lord,
            start_jd: d.start_jd,
            end_jd: d.end_jd,
            start_date_formatted,
            end_date_formatted,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiDashaPeriod {
    pub lord: String,
    pub start_jd: f64,
    pub end_jd: f64,
    pub start_date_formatted: String,
    pub end_date_formatted: String,
    pub sub_periods: Vec<FfiAntardashaPeriod>,
}

impl From<DashaPeriodInfo> for FfiDashaPeriod {
    fn from(d: DashaPeriodInfo) -> Self {
        let sub_periods = d.sub_periods.into_iter().map(Into::into).collect();
        let head = FfiAntardashaPeriod::from(DashaPeriodInfo {
            lord: d.lord,
            start_jd: d.start_jd,
            end_jd: d.end_jd,
            sub_periods: Vec::new(),
        });
        Self {
            lord: head.lord,
            start_jd: head.start_jd,
            end_jd: head.end_jd,
            start_date_formatted: head.start_date_formatted,
            end_date_formatted: head.end_date_formatted,
            sub_periods,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiVedicChart {
    pub lagna_sidereal: f64,
    pub lagna_sign: i32,
    pub wholesign_bhavas: Vec<f64>,
    pub planets: Vec<FfiVedicPlanet>,
    pub vargas: HashMap<String, FfiVargaChart>,
    pub vimshottari_dashas: Vec<FfiDashaPeriod>,
    pub chara_karakas: Vec<FfiVedicKaraka>,
    pub drishti: Vec<FfiVedicDrishti>,
    pub arudha_padas: Vec<FfiVedicArudhaPada>,
    pub ashtakavarga: FfiVedicAshtakavarga,
    pub panchanga: FfiVedicPanchanga,
    pub ayanamsha_name: String,
    pub ayanamsha_deg: f64,
}

impl From<VedicChart> for FfiVedicChart {
    fn from(c: VedicChart) -> Self {
        Self {
            lagna_sidereal: c.lagna_sidereal,
            lagna_sign: i32::from(c.lagna_sign),
            wholesign_bhavas: c.wholesign_bhavas.to_vec(),
            planets: c.planets.into_iter().map(Into::into).collect(),
            vargas: c.vargas.into_iter().map(|(k, v)| (varga_code(k), v.into())).collect(),
            vimshottari_dashas: c.vimshottari_dashas.into_iter().map(Into::into).collect(),
            chara_karakas: c.chara_karakas.into_iter().map(Into::into).collect(),
            drishti: c.drishti.into_iter().map(Into::into).collect(),
            arudha_padas: c.arudha_padas.into_iter().map(Into::into).collect(),
            ashtakavarga: c.ashtakavarga.into(),
            panchanga: c.panchanga.into(),
            ayanamsha_name: c.ayanamsha_name,
            ayanamsha_deg: c.ayanamsha_deg,
        }
    }
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiVedicCalculationOutput {
    pub timezone_id: String,
    pub utc_offset_hours: f64,
    pub vedic: FfiVedicChart,
}

impl From<VedicCalculationOutput> for FfiVedicCalculationOutput {
    fn from(o: VedicCalculationOutput) -> Self {
        Self {
            timezone_id: o.timezone_id,
            utc_offset_hours: o.utc_offset_hours,
            vedic: o.vedic.into(),
        }
    }
}

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiVargaDefinition {
    pub code: String,
    pub name: String,
    pub title: String,
}
