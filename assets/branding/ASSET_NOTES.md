# BaranTV branding and wallpaper assets

These are runtime assets, separate from the six UI reference mockups in docs/ui-design/launcher.

- ambient_mountains.png — 3840 × 2160 PNG, upscaled from the generated 1672 × 941 wallpaper. No UI content. Use a suitably sampled/downscaled bitmap if needed for the TV's limited RAM.
- barantv_logo.png — 2172 × 724 RGBA wordmark, verified over dark background. Use proportionally scaled in the launcher header.
- app_icon.png — 1024 × 1024 opaque PNG icon master. Generate appropriate Android mipmap sizes and verify adaptive-mask safe area.
- tv_banner.png — 320 × 180 PNG Android TV banner, downscaled from generated high-resolution artwork.

Copy source assets into the appropriate Android resource folders through the project build pipeline. Keep the original PNGs here as design assets. The actual launcher must render UI components, not the reference screenshots.
