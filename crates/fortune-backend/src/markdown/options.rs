//! Section-level selective export options for Saju, Western, and Vedic Markdown reports.

use serde::{Deserialize, Serialize};

fn default_true() -> bool {
    true
}

/// Selective export switches for Saju Markdown reports (all `true` by default).
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub struct SajuMarkdownOptions {
    #[serde(default = "default_true")]
    pub include_meta: bool,
    #[serde(default = "default_true")]
    pub include_pillars: bool,
    #[serde(default = "default_true")]
    pub include_daeun: bool,
}

impl Default for SajuMarkdownOptions {
    fn default() -> Self {
        Self {
            include_meta: true,
            include_pillars: true,
            include_daeun: true,
        }
    }
}

/// Selective export switches for Western Natal / Horary Markdown reports (all `true` by default).
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub struct WesternMarkdownOptions {
    #[serde(default = "default_true")]
    pub include_meta: bool,
    #[serde(default = "default_true")]
    pub include_planets: bool,
    #[serde(default = "default_true")]
    pub include_aspects: bool,
    #[serde(default = "default_true")]
    pub include_dignities: bool,
    #[serde(default = "default_true")]
    pub include_moon: bool,
    #[serde(default = "default_true")]
    pub include_hours: bool,
    #[serde(default = "default_true")]
    pub include_dynamic_aspects: bool,
    #[serde(default = "default_true")]
    pub include_receptions: bool,
    #[serde(default = "default_true")]
    pub include_stars: bool,
    #[serde(default = "default_true")]
    pub include_parts: bool,
    #[serde(default = "default_true")]
    pub include_profection: bool,
    #[serde(default = "default_true")]
    pub include_returns: bool,
    #[serde(default = "default_true")]
    pub include_progressions: bool,
    #[serde(default = "default_true")]
    pub include_transits_directions: bool,
}

impl Default for WesternMarkdownOptions {
    fn default() -> Self {
        Self {
            include_meta: true,
            include_planets: true,
            include_aspects: true,
            include_dignities: true,
            include_moon: true,
            include_hours: true,
            include_dynamic_aspects: true,
            include_receptions: true,
            include_stars: true,
            include_parts: true,
            include_profection: true,
            include_returns: true,
            include_progressions: true,
            include_transits_directions: true,
        }
    }
}

/// Selective export switches for Vedic Natal / Prashna Markdown reports (all `true` by default).
#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize, Deserialize)]
pub struct VedicMarkdownOptions {
    #[serde(default = "default_true")]
    pub include_meta: bool,
    #[serde(default = "default_true")]
    pub include_rasi: bool,
    #[serde(default = "default_true")]
    pub include_indicators: bool,
    #[serde(default = "default_true")]
    pub include_vargas: bool,
    #[serde(default = "default_true")]
    pub include_dasha: bool,
}

impl Default for VedicMarkdownOptions {
    fn default() -> Self {
        Self {
            include_meta: true,
            include_rasi: true,
            include_indicators: true,
            include_vargas: true,
            include_dasha: true,
        }
    }
}
