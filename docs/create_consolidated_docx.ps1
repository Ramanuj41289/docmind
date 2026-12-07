# create_consolidated_docx.ps1
# Builds a valid OpenXML .docx from the four source markdown files.
# Properly escapes ALL XML-unsafe characters and strips XML 1.0 control chars.

$docsDir = "C:\Users\raman\eclipse-workspace\docmind-backend\docs"
$outDocx  = "$docsDir\ConsolidatedBackendDiagrams.docx"
$tempDir  = "$env:TEMP\docx_build_$(Get-Random)"

# --- escape XML 1.0 special chars AND strip invalid control chars ---
function Escape-Xml([string]$s) {
    # Strip characters that are illegal in XML 1.0
    $s = [regex]::Replace($s, '[\x00-\x08\x0B\x0C\x0E-\x1F]', '')
    # Escape the five XML entities
    $s = $s -replace '&',  '&amp;'
    $s = $s -replace '<',  '&lt;'
    $s = $s -replace '>',  '&gt;'
    $s = $s -replace '"',  '&quot;'
    $s = $s -replace "'",  '&apos;'
    return $s
}

# --- source files in display order ---
$sources = @(
    @{ Title = "Chat Memory and DB Architecture";     File = "$docsDir\CHAT_MEMORY_DB_ARCHITECTURE.md" },
    @{ Title = "Backend and Frontend Changes";         File = "$docsDir\Changes_to_backend_n_frontend.md" },
    @{ Title = "Frontend Build Prompt";                File = "$docsDir\FRONTEND_BUILD_PROMPT.md" },
    @{ Title = "User Document Isolation Analysis";     File = "$docsDir\USER_DOCUMENT_ISOLATION_ANALYSIS.md" }
)

# --- build document body paragraphs ---
$paras = [System.Text.StringBuilder]::new()

# Title paragraph
[void]$paras.AppendLine('<w:p><w:pPr><w:pStyle w:val="Title"/></w:pPr><w:r><w:t>Consolidated Backend Diagrams</w:t></w:r></w:p>')

foreach ($src in $sources) {
    # Heading 1
    $h = Escape-Xml $src.Title
    [void]$paras.AppendLine("<w:p><w:pPr><w:pStyle w:val=""Heading1""/></w:pPr><w:r><w:t>$h</w:t></w:r></w:p>")

    if (Test-Path $src.File) {
        $lines = [System.IO.File]::ReadAllLines($src.File, [System.Text.Encoding]::UTF8)
        foreach ($line in $lines) {
            $esc = Escape-Xml $line.TrimEnd()
            [void]$paras.AppendLine("<w:p><w:r><w:t xml:space=""preserve"">$esc</w:t></w:r></w:p>")
        }
    } else {
        [void]$paras.AppendLine("<w:p><w:r><w:t>[File not found: $(Escape-Xml $src.File)]</w:t></w:r></w:p>")
    }
}

# --- full document.xml ---
$documentXml = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' + [Environment]::NewLine +
'<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">' + [Environment]::NewLine +
'  <w:body>' + [Environment]::NewLine +
$paras.ToString() +
'    <w:sectPr/>' + [Environment]::NewLine +
'  </w:body>' + [Environment]::NewLine +
'</w:document>'

# --- create temp folder structure ---
New-Item -ItemType Directory -Force -Path "$tempDir\_rels"      | Out-Null
New-Item -ItemType Directory -Force -Path "$tempDir\word\_rels" | Out-Null

$utf8NoBom = New-Object System.Text.UTF8Encoding $false

# [Content_Types].xml
$ct = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>'
[System.IO.File]::WriteAllText("$tempDir\[Content_Types].xml", $ct, $utf8NoBom)

# _rels/.rels
$rels = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>'
[System.IO.File]::WriteAllText("$tempDir\_rels\.rels", $rels, $utf8NoBom)

# word/_rels/document.xml.rels
$wordRels = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"/>'
[System.IO.File]::WriteAllText("$tempDir\word\_rels\document.xml.rels", $wordRels, $utf8NoBom)

# word/document.xml
[System.IO.File]::WriteAllText("$tempDir\word\document.xml", $documentXml, $utf8NoBom)

# --- package as .docx (zip then rename) ---
$zipPath = "$tempDir\output.zip"
if (Test-Path $outDocx) { Remove-Item -Force $outDocx }
Add-Type -AssemblyName System.IO.Compression.FileSystem
[System.IO.Compression.ZipFile]::CreateFromDirectory($tempDir, $zipPath)
Copy-Item -Path $zipPath -Destination $outDocx -Force

# --- cleanup ---
Remove-Item -Recurse -Force $tempDir

Write-Host "SUCCESS: $outDocx"
