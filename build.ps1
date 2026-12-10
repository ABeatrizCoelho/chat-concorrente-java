$ErrorActionPreference = 'Stop'

$javac = (Get-Command javac -CommandType Application).Source
$jar = Get-Command jar -CommandType Application -ErrorAction SilentlyContinue
if ($jar) {
    $jarPath = $jar.Source
} else {
    # No Windows, o atalho do javac pode estar no PATH sem o jar.
    $propriedades = & {
        $ErrorActionPreference = 'Continue'
        & $javac '-J-XshowSettings:properties' -version 2>&1
    }
    $linha = $propriedades | Select-String '^\s*java\.home\s*=\s*(.+)$'
    if (-not $linha) { throw 'JDK nao encontrado.' }
    $jarPath = Join-Path $linha.Matches[0].Groups[1].Value 'bin/jar.exe'
}

$temporario = (Resolve-Path -LiteralPath ([IO.Path]::GetTempPath())).ProviderPath
$nome = 'chat-java-' + [guid]::NewGuid().ToString('N')
$classes = (New-Item -ItemType Directory -Path (Join-Path $temporario $nome)).FullName
$fontes = Join-Path $PSScriptRoot 'src/chat'
$comuns = @('Mensagem.java', 'Conexao.java', 'Log.java')

try {
    foreach ($programa in 'Servidor', 'Cliente') {
        $destino = (New-Item -ItemType Directory -Path (Join-Path $classes $programa)).FullName
        $nomes = $comuns + "$programa.java"
        if ($programa -eq 'Servidor') { $nomes += 'Participante.java', 'ServicoMensagem.java' }
        $arquivos = $nomes | ForEach-Object { Join-Path $fontes $_ }
        & $javac --release 17 -encoding UTF-8 -d $destino @arquivos
        if ($LASTEXITCODE -ne 0) { throw "Falha ao compilar $programa." }
        $arquivoJar = Join-Path $PSScriptRoot "$programa.jar"
        & $jarPath --create --file $arquivoJar --main-class "chat.$programa" -C $destino .
        if ($LASTEXITCODE -ne 0) { throw "Falha ao empacotar $programa." }
    }
} finally {
    $resolvido = (Resolve-Path -LiteralPath $classes).ProviderPath
    if ($resolvido -eq (Join-Path $temporario $nome)) {
        Remove-Item -LiteralPath $resolvido -Recurse -Force
    }
}
