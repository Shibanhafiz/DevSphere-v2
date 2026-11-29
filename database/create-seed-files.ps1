$ErrorActionPreference = "Stop"
$root = Join-Path (Get-Location) "devsphere-storage"
$files = @(
  @{ Path = "projects/1/uploaded-files/seed-product-brief.md"; Content = "# Orbit UI product brief`n`nGoal: a dependable component library for product teams.`nOwners: Alex Morgan, Jamie Lee`n" },
  @{ Path = "projects/1/uploaded-files/seed-design-tokens.json"; Content = "{`"color`":{`"violet`":`"#8b5cf6`"},`"radius`":{`"card`":`"12px`"}}`n" },
  @{ Path = "projects/1/uploaded-files/seed-architecture-notes.md"; Content = "# Architecture notes`n`nComponents are grouped by primitive, pattern, and layout. Each package publishes types with its entry point.`n" },
  @{ Path = "projects/2/uploaded-files/seed-editor-wireframes.md"; Content = "# Editor wireframes`n`nDraft layout: toolbar, note list, and focused writing surface.`n" },
  @{ Path = "projects/4/uploaded-files/seed-api-reference.md"; Content = "# API reference`n`nAll endpoints require an authenticated session and CSRF token for writes.`n" }
)
foreach ($file in $files) {
  $target = Join-Path $root ($file.Path -replace '/', '\')
  $parent = Split-Path -Parent $target
  if (-not (Test-Path -LiteralPath $parent)) { New-Item -ItemType Directory -Path $parent -Force | Out-Null }
  [System.IO.File]::WriteAllText($target, $file.Content, (New-Object System.Text.UTF8Encoding($false)))
}
$files | ForEach-Object {
  $target = Join-Path $root ($_.Path -replace '/', '\')
  "{0} {1}" -f $_.Path, (Get-Item -LiteralPath $target).Length
}
