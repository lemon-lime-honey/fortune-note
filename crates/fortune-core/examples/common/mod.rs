#![allow(dead_code, unused_imports)]

pub use fortune_core::celestial::{
    format_longitude_dm, format_longitude_dms, ZODIAC_SIGNS,
};
use fortune_core::vedic::RASHI_NAMES;

pub fn short_rashi_name(sign_idx: usize) -> &'static str {
    let full = RASHI_NAMES[sign_idx % 12];
    full.split(" (").next().unwrap_or(full)
}

pub fn format_rashi(sign_idx: u8, deg_in_sign: f64) -> String {
    let d = deg_in_sign.floor() as u32;
    let m = ((deg_in_sign - f64::from(d)) * 60.0).floor() as u32;
    format!("{} {:02}°{:02}'", short_rashi_name(usize::from(sign_idx)), d, m.min(59))
}

pub fn print_required_birth_args() {
    eprintln!("  <year>         : Calendar year (e.g. 1990)");
    eprintln!("  <month>        : Month 1-12");
    eprintln!("  <day>          : Day 1-31");
    eprintln!("  <hour>         : Birth hour 0-23");
    eprintln!("  <minute>       : Birth minute 0-59");
    eprintln!("  <latitude>     : Observer latitude -90.0 to 90.0 (e.g. 37.5665)");
    eprintln!("  <longitude>    : Observer longitude -180.0 to 180.0 (e.g. 126.9780)");
    eprintln!("  <gender>       : 'male' / '남' or 'female' / '여'");
}
