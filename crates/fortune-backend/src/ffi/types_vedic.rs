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

impl_ffi_record_from!(VedicPlanet => FfiVedicPlanet, |p| {
    copy: [name, sidereal_longitude, sign_degree, nakshatra_name, is_retrograde, latitude],
    i32_from: [sign_index, nakshatra_pada, house],
    map: {
        dignity: p.dignity.as_str().to_string(),
        combustion: p.combustion.as_str().to_string(),
    },
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiVedicKaraka {
    pub karaka: String,
    pub planet: String,
    pub effective_degree: f64,
}

impl_ffi_record_from!(VedicKarakaInfo => FfiVedicKaraka, |k| {
    copy: [karaka, planet, effective_degree],
});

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

impl_ffi_record_from!(VedicDrishtiInfo => FfiVedicDrishti, |d| {
    copy: [from_planet, aspected_planets],
    i32_from: [from_sign, from_house, aspect_offset, target_sign, target_house],
});

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiVedicArudhaPada {
    pub bhava: i32,
    pub code: String,
    pub name: String,
    pub sign_index: i32,
    pub sign_name: String,
    pub house_from_lagna: i32,
}

impl_ffi_record_from!(VedicArudhaPada => FfiVedicArudhaPada, |a| {
    copy: [code, name, sign_name],
    i32_from: [bhava, sign_index, house_from_lagna],
});

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiBhinnaAshtakavargaRow {
    pub planet: String,
    pub bindus: Vec<i32>,
    pub total: i32,
}

impl_ffi_record_from!(BhinnaAshtakavargaRow => FfiBhinnaAshtakavargaRow, |r| {
    copy: [planet],
    i32_from: [total],
    map: { bindus: r.bindus.into_iter().map(i32::from).collect() },
});

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiVedicAshtakavarga {
    pub bhinna: Vec<FfiBhinnaAshtakavargaRow>,
    pub sarva: Vec<i32>,
    pub total_bindus: i32,
}

impl_ffi_record_from!(VedicAshtakavarga => FfiVedicAshtakavarga, |a| {
    i32_from: [total_bindus],
    vec_into: [bhinna],
    map: { sarva: a.sarva.into_iter().map(i32::from).collect() },
});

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

impl_ffi_record_from!(VedicPanchanga => FfiVedicPanchanga, |p| {
    copy: [tithi_name, paksha, vara_name, vara_lord, nakshatra_name, nakshatra_lord, yoga_name, karana_name],
    i32_from: [tithi_number, nakshatra_pada],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiVargaPlacement {
    pub planet_name: String,
    pub sign_index: i32,
    pub sign_degree: f64,
    pub house: i32,
    pub is_retrograde: bool,
}

impl_ffi_record_from!(VargaPlacement => FfiVargaPlacement, |v| {
    copy: [planet_name, sign_degree, is_retrograde],
    i32_from: [sign_index, house],
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiVargaChart {
    pub division: String,
    pub lagna_sign: i32,
    pub placements: Vec<FfiVargaPlacement>,
}

pub(crate) fn varga_code(div: VargaDivision) -> String {
    format!("{:?}", div)
}

impl_ffi_record_from!(VargaChart => FfiVargaChart, |c| {
    i32_from: [lagna_sign],
    vec_into: [placements],
    map: { division: varga_code(c.division) },
});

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

impl FfiAntardashaPeriod {
    fn from_period(d: DashaPeriodInfo, offset_days: f64) -> Self {
        let start_date_formatted = format_jd_dot_date(d.start_jd + offset_days);
        let end_date_formatted = format_jd_dot_date(d.end_jd + offset_days);
        Self {
            lord: d.lord,
            start_jd: d.start_jd,
            end_jd: d.end_jd,
            start_date_formatted,
            end_date_formatted,
        }
    }
}

impl From<DashaPeriodInfo> for FfiAntardashaPeriod {
    fn from(d: DashaPeriodInfo) -> Self {
        Self::from_period(d, 0.0)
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

impl FfiDashaPeriod {
    fn from_period(d: DashaPeriodInfo, offset_days: f64) -> Self {
        let sub_periods = d
            .sub_periods
            .into_iter()
            .map(|s| FfiAntardashaPeriod::from_period(s, offset_days))
            .collect();
        let head = FfiAntardashaPeriod::from_period(
            DashaPeriodInfo {
                lord: d.lord,
                start_jd: d.start_jd,
                end_jd: d.end_jd,
                sub_periods: Vec::new(),
            },
            offset_days,
        );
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

impl From<DashaPeriodInfo> for FfiDashaPeriod {
    fn from(d: DashaPeriodInfo) -> Self {
        Self::from_period(d, 0.0)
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

impl_ffi_record_from!(VedicChart => FfiVedicChart, |c| {
    copy: [lagna_sidereal, ayanamsha_name, ayanamsha_deg],
    i32_from: [lagna_sign],
    into: [ashtakavarga, panchanga],
    vec_into: [planets, chara_karakas, drishti, arudha_padas],
    map: {
        wholesign_bhavas: c.wholesign_bhavas.to_vec(),
        vargas: c.vargas.into_iter().map(|(k, v)| (varga_code(k), v.into())).collect(),
        vimshottari_dashas: {
            let offset_days = c.utc_offset_hours / 24.0;
            c.vimshottari_dashas
                .into_iter()
                .map(|d| FfiDashaPeriod::from_period(d, offset_days))
                .collect()
        },
    },
});

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FfiVedicCalculationOutput {
    pub timezone_id: String,
    pub utc_offset_hours: f64,
    pub vedic: FfiVedicChart,
}

impl_ffi_record_from!(VedicCalculationOutput => FfiVedicCalculationOutput, |o| {
    copy: [timezone_id, utc_offset_hours],
    into: [vedic],
});

#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct FfiVargaDefinition {
    pub code: String,
    pub name: String,
    pub title: String,
}
