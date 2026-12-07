# create_consolidated_docx_v2.ps1
# Generates a schema-valid OpenXML .docx using .NET XmlWriter for proper escaping.

Add-Type -AssemblyName System.IO.Compression.FileSystem
Add-Type -AssemblyName System.IO.Compression

$docsDir = "C:\Users\raman\eclipse-workspace\docmind-backend\docs"
$outDocx  = "$docsDir\ConsolidatedBackendDiagrams.docx"
$tempDir  = [System.IO.Path]::Combine([System.IO.Path]::GetTempPath(), "docx_v2_$(Get-Random)")

$sources = @(
    @{ Title = "Chat Memory and DB Architecture";     File = "$docsDir\CHAT_MEMORY_DB_ARCHITECTURE.md" },
    @{ Title = "Backend and Frontend Changes";         File = "$docsDir\Changes_to_backend_n_frontend.md" },
    @{ Title = "Frontend Build Prompt";                File = "$docsDir\FRONTEND_BUILD_PROMPT.md" },
    @{ Title = "User Document Isolation Analysis";     File = "$docsDir\USER_DOCUMENT_ISOLATION_ANALYSIS.md" }
)

# Remove invalid XML chars (control chars except tab/newline/cr)
function CleanXml($s) {
    if ($null -eq $s) { return "" }
    # Replace form-feed, vertical-tab, and other C0/C1 controls
    $sb = [System.Text.StringBuilder]::new($s.Length)
    foreach ($c in $s.ToCharArray()) {
        $cp = [int]$c
        if ($cp -eq 9 -or $cp -eq 10 -or $cp -eq 13 -or ($cp -ge 0x20 -and $cp -le 0xD7FF) -or ($cp -ge 0xE000 -and $cp -le 0xFFFD)) {
            [void]$sb.Append($c)
        }
    }
    return $sb.ToString()
}

# Create folder structure
[System.IO.Directory]::CreateDirectory("$tempDir\_rels")       | Out-Null
[System.IO.Directory]::CreateDirectory("$tempDir\word\_rels")  | Out-Null

# ── [Content_Types].xml ─────────────────────────────────────────────────────
$ct = [xml]@'
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml"  ContentType="application/xml"/>
  <Override PartName="/word/document.xml"
            ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>
'@
$ct.Save("$tempDir\[Content_Types].xml")

# ── _rels/.rels ──────────────────────────────────────────────────────────────
$rels = [xml]@'
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1"
    Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument"
    Target="word/document.xml"/>
</Relationships>
'@
$rels.Save("$tempDir\_rels\.rels")

# ── word/_rels/document.xml.rels ─────────────────────────────────────────────
$drels = [xml]@'
<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"/>
'@
$drels.Save("$tempDir\word\_rels\document.xml.rels")

# ── word/document.xml (built with XmlWriter) ─────────────────────────────────
$docPath  = "$tempDir\word\document.xml"
$settings = [System.Xml.XmlWriterSettings]::new()
$settings.Encoding    = [System.Text.Encoding]::UTF8
$settings.Indent      = $true
$settings.IndentChars = "  "

$w = [System.Xml.XmlWriter]::Create($docPath, $settings)

$wNS  = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
$mcNS = "http://schemas.openxmlformats.org/markup-compatibility/2006"

$w.WriteStartDocument($true)
$w.WriteStartElement("w", "document", $wNS)
$w.WriteAttributeString("xmlns", "mc", $null, $mcNS)
$w.WriteAttributeString("mc", "Ignorable", $mcNS, "")

  $w.WriteStartElement("w", "body", $wNS)

  # Helper: write a paragraph with optional bold style
  function WritePara($writer, $wNS, $text, [bool]$bold=$false, [bool]$heading=$false, [int]$lvl=1) {
      $writer.WriteStartElement("w", "p", $wNS)
        if ($heading) {
            $writer.WriteStartElement("w", "pPr", $wNS)
              $writer.WriteStartElement("w", "pStyle", $wNS)
              $writer.WriteAttributeString("w", "val", $wNS, "Heading$lvl")
              $writer.WriteEndElement()
            $writer.WriteEndElement()
        }
        $writer.WriteStartElement("w", "r", $wNS)
          if ($bold) {
              $writer.WriteStartElement("w", "rPr", $wNS)
                $writer.WriteElementString("w","b",$wNS,"")
              $writer.WriteEndElement()
          }
          $writer.WriteStartElement("w", "t", $wNS)
          $writer.WriteAttributeString("xml", "space", "http://www.w3.org/XML/1998/namespace", "preserve")
          $writer.WriteString($text)
          $writer.WriteEndElement() # t
        $writer.WriteEndElement()   # r
      $writer.WriteEndElement()     # p
  }

  # Title paragraph
  WritePara $w $wNS "Consolidated Backend Diagrams" $true $false

  foreach ($src in $sources) {
      # Section heading
      WritePara $w $wNS $src.Title $false $true 1

      if ([System.IO.File]::Exists($src.File)) {
          $lines = [System.IO.File]::ReadAllLines($src.File, [System.Text.Encoding]::UTF8)
          foreach ($line in $lines) {
              $clean = CleanXml $line.TrimEnd()
              WritePara $w $wNS $clean $false $false
          }
      } else {
          WritePara $w $wNS "[File not found: $($src.File)]" $false $false
      }
  }

  # Required sectPr
  $w.WriteStartElement("w", "sectPr", $wNS)
  $w.WriteEndElement()

  $w.WriteEndElement() # body
$w.WriteEndElement()   # document
$w.WriteEndDocument()
$w.Flush()
$w.Close()

Write-Host "document.xml written to $docPath"

# ── Pack into .docx (zip) ─────────────────────────────────────────────────────
if ([System.IO.File]::Exists($outDocx)) { [System.IO.File]::Delete($outDocx) }

$zipStream  = [System.IO.File]::Open($outDocx, [System.IO.FileMode]::Create)
$zipArchive = [System.IO.Compression.ZipArchive]::new($zipStream, [System.IO.Compression.ZipArchiveMode]::Create)

function AddEntry($archive, $entryName, $filePath) {
    $entry  = $archive.CreateEntry($entryName, [System.IO.Compression.CompressionLevel]::Optimal)
    $dst    = $entry.Open()
    $src    = [System.IO.File]::OpenRead($filePath)
    $src.CopyTo($dst)
    $src.Close()
    $dst.Close()
}

AddEntry $zipArchive "[Content_Types].xml"         "$tempDir\[Content_Types].xml"
AddEntry $zipArchive "_rels/.rels"                 "$tempDir\_rels\.rels"
AddEntry $zipArchive "word/document.xml"           "$tempDir\word\document.xml"
AddEntry $zipArchive "word/_rels/document.xml.rels" "$tempDir\word\_rels\document.xml.rels"

$zipArchive.Dispose()
$zipStream.Dispose()

# Cleanup
[System.IO.Directory]::Delete($tempDir, $true)

Write-Host "SUCCESS: $outDocx"
