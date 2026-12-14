# Draws proposed Play Store art (512x512 icon, 1024x500 feature graphic) into assets/store/proposed-*.png.
# These are drafts for the owner to accept or replace; the placeholders are left untouched.
Add-Type -AssemblyName System.Drawing
$out = Join-Path $PSScriptRoot '..\..\assets\store'
$red = [System.Drawing.Color]::FromArgb(0xC6, 0x28, 0x28)
$ink = [System.Drawing.Color]::FromArgb(0x12, 0x12, 0x12)
$white = [System.Drawing.Color]::White
$grey = [System.Drawing.Color]::FromArgb(0x9E, 0x9E, 0x9E)

function New-Canvas([int]$w, [int]$h, $bg) {
    $bmp = New-Object System.Drawing.Bitmap $w, $h
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = 'AntiAlias'; $g.TextRenderingHint = 'AntiAliasGridFit'
    $g.Clear($bg)
    return $bmp, $g
}

# Draws $word centred on $cx with letter $orp in the accent colour, plus guide ticks above and below it.
function Draw-Word($g, [string]$word, [int]$orp, [float]$cx, [float]$cy, $font, $fg, $accent, $tick) {
    $fmt = [System.Drawing.StringFormat]::GenericTypographic
    $before = $word.Substring(0, $orp); $mid = $word.Substring($orp, 1); $after = $word.Substring($orp + 1)
    $wBefore = if ($before) { $g.MeasureString($before, $font, 10000, $fmt).Width } else { 0 }
    $wMid = $g.MeasureString($mid, $font, 10000, $fmt).Width
    $h = $g.MeasureString($word, $font, 10000, $fmt).Height
    # The focus letter's centre sits on $cx, as in the reader.
    $x = $cx - $wBefore - $wMid / 2; $y = $cy - $h / 2
    $g.DrawString($before, $font, (New-Object System.Drawing.SolidBrush $fg), $x, $y, $fmt)
    $g.DrawString($mid, $font, (New-Object System.Drawing.SolidBrush $accent), $x + $wBefore, $y, $fmt)
    $g.DrawString($after, $font, (New-Object System.Drawing.SolidBrush $fg), $x + $wBefore + $wMid, $y, $fmt)
    $pen = New-Object System.Drawing.Pen $tick, ([Math]::Max(3, $h * 0.05))
    $g.DrawLine($pen, $cx, $y - $h * 0.30, $cx, $y - $h * 0.08)
    $g.DrawLine($pen, $cx, $y + $h * 1.08, $cx, $y + $h * 1.30)
}

# Icon: dark square (Play applies its own rounding), "Read" with the focus letter in red.
$bmp, $g = New-Canvas 512 512 $ink
$font = New-Object System.Drawing.Font 'Segoe UI', 150, ([System.Drawing.FontStyle]::Bold), ([System.Drawing.GraphicsUnit]::Pixel)
# Shift left so the whole word, not just its focus letter, sits in the middle of the icon.
$fmt = [System.Drawing.StringFormat]::GenericTypographic
$full = $g.MeasureString('Read', $font, 10000, $fmt).Width
$toMid = $g.MeasureString('R', $font, 10000, $fmt).Width + $g.MeasureString('e', $font, 10000, $fmt).Width / 2
Draw-Word $g 'Read' 1 (256 - $full / 2 + $toMid) 256 $font $white $red $grey
$bmp.Save((Join-Path $out 'proposed-hi-res-icon.png'), [System.Drawing.Imaging.ImageFormat]::Png); $g.Dispose(); $bmp.Dispose()

# Feature graphic: title and tagline on the left, a word in the reader on the right.
$bmp, $g = New-Canvas 1024 500 $ink
$title = New-Object System.Drawing.Font 'Segoe UI', 84, ([System.Drawing.FontStyle]::Bold), ([System.Drawing.GraphicsUnit]::Pixel)
$tag = New-Object System.Drawing.Font 'Segoe UI', 34, ([System.Drawing.FontStyle]::Regular), ([System.Drawing.GraphicsUnit]::Pixel)
$g.DrawString('RapidRead', $title, (New-Object System.Drawing.SolidBrush $white), 60, 150)
$g.DrawString("Read faster, one word at a time.", $tag, (New-Object System.Drawing.SolidBrush $grey), 66, 268)
$g.FillRectangle((New-Object System.Drawing.SolidBrush $red), 66, 330, 120, 8)
$word = New-Object System.Drawing.Font 'Segoe UI', 96, ([System.Drawing.FontStyle]::Bold), ([System.Drawing.GraphicsUnit]::Pixel)
Draw-Word $g 'faster' 2 800 250 $word $white $red $grey
$bmp.Save((Join-Path $out 'proposed-feature-graphic.png'), [System.Drawing.Imaging.ImageFormat]::Png); $g.Dispose(); $bmp.Dispose()
Write-Host "Wrote proposed art to $out"
