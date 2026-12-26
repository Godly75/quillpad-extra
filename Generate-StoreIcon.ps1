$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$destination = Join-Path $PSScriptRoot 'fastlane/metadata/android/en-US/images/icon.png'
$bitmap = [System.Drawing.Bitmap]::new(512, 512)
$graphics = [System.Drawing.Graphics]::FromImage($bitmap)
$background = [System.Drawing.SolidBrush]::new([System.Drawing.ColorTranslator]::FromHtml('#123A48'))
$white = [System.Drawing.Pen]::new([System.Drawing.Color]::White, 3)
$mint = [System.Drawing.Pen]::new([System.Drawing.ColorTranslator]::FromHtml('#83E3C5'), 3)
$outline = [System.Drawing.Drawing2D.GraphicsPath]::new()
try {
    $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $graphics.ScaleTransform(512 / 108, 512 / 108)
    $outline.AddArc(0, 0, 44, 44, 180, 90)
    $outline.AddArc(64, 0, 44, 44, 270, 90)
    $outline.AddArc(64, 64, 44, 44, 0, 90)
    $outline.AddArc(0, 64, 44, 44, 90, 90)
    $outline.CloseFigure()
    $graphics.FillPath($background, $outline)
    foreach ($pen in @($white, $mint)) {
        $pen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
        $pen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
        $pen.LineJoin = [System.Drawing.Drawing2D.LineJoin]::Round
    }
    $graphics.DrawRectangle($white, 32, 32, 10, 10)
    $graphics.DrawLine($white, 49, 37, 76, 37)
    $graphics.DrawRectangle($mint, 44, 50, 10, 10)
    $graphics.DrawLine($mint, 61, 55, 76, 55)
    $graphics.DrawRectangle($white, 32, 68, 10, 10)
    $graphics.DrawLine($white, 49, 73, 76, 73)
    $bitmap.Save($destination, [System.Drawing.Imaging.ImageFormat]::Png)
    Write-Output "Generated $destination"
} finally {
    $outline.Dispose()
    $mint.Dispose()
    $white.Dispose()
    $background.Dispose()
    $graphics.Dispose()
    $bitmap.Dispose()
}
