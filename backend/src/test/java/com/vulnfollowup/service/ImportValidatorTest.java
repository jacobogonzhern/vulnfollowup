package com.vulnfollowup.service;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.AssetStatus;
import com.vulnfollowup.dto.ImportRecordDto;
import com.vulnfollowup.validation.CvssValidator;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias del validador de la importación (sin base de datos) y de los ficheros de seed:
 * el correcto tiene 20 o más registros y no da errores; el erróneo da un error por cada fallo preparado.
 */
class ImportValidatorTest {

    private static final String VECTOR = "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H";

    private final ImportValidator validator = new ImportValidator(new CvssValidator());
    private final JsonMapper mapper = JsonMapper.builder().build();

    private Map<String, Asset> assets(String... names) {
        Map<String, Asset> map = new HashMap<>();
        for (String name : names) {
            Asset asset = new Asset();
            asset.setName(name);
            asset.setStatus(AssetStatus.ACTIVE);
            map.put(ImportValidator.assetKey(name), asset);
        }
        return map;
    }

    private ImportRecordDto record(String identifier, String asset, String severity, String status) {
        return new ImportRecordDto(identifier, "Título", "Descripción", "2026-10-01", List.of(asset), "3.1", VECTOR,
                new BigDecimal("9.8"), severity, status, List.of());
    }

    private List<ImportRecordDto> readSeed(String file) throws IOException {
        try (InputStream in = Files.newInputStream(Path.of("../data", file))) {
            return mapper.readValue(in, new TypeReference<List<ImportRecordDto>>() { });
        }
    }

    /** Un mapa con los activos de data/activos.json, para validar los ficheros de vulnerabilidades. */
    private Map<String, Asset> seedAssets() throws IOException {
        List<Map<String, Object>> raw;
        try (InputStream in = Files.newInputStream(Path.of("../data", "activos.json"))) {
            raw = mapper.readValue(in, new TypeReference<List<Map<String, Object>>>() { });
        }
        return assets(raw.stream().map(a -> (String) a.get("name")).toArray(String[]::new));
    }

    @Test
    void registroCorrectoNoDaErrores() {
        List<String> errors = validator.validate(List.of(record("VFU-1", "API", "CRITICA", "ABIERTA")),
                assets("API"), Set.of());
        assertTrue(errors.isEmpty(), errors.toString());
    }

    @Test
    void ficheroCorrectoDeSeedTiene20OMasRegistrosYNoDaErrores() throws IOException {
        List<ImportRecordDto> records = readSeed("vulnerabilidades-ok.json");
        assertTrue(records.size() >= 20, "tiene " + records.size());
        List<String> errors = validator.validate(records, seedAssets(), Set.of());
        assertTrue(errors.isEmpty(), errors.toString());
    }

    @Test
    void ficheroErroneoDeSeedInformaDeTodosLosErroresConSuNumeroDeRegistro() throws IOException {
        List<String> errors = validator.validate(readSeed("vulnerabilidades-error.json"), seedAssets(), Set.of());
        String all = String.join("\n", errors);
        assertTrue(all.contains("Registro 2: assetNames: no existe el activo 'Activo que no existe'"), all);
        assertTrue(all.contains("Registro 3: severity:"), all);
        assertTrue(all.contains("Registro 4: vector: Falta la métrica obligatoria A"), all);
        assertTrue(all.contains("Registro 5: identifier: VFU-0001 está repetido en el fichero"), all);
        assertTrue(all.contains("Registro 6: status: valor no válido 'EN_PAUSA'"), all);
        assertTrue(all.contains("Registro 7: baseScore:"), all);
        assertTrue(all.contains("Registro 8: title: es obligatorio"), all);
        assertEquals(7, errors.stream().map(e -> e.substring(0, e.indexOf(':'))).distinct().count(), all);
    }

    @Test
    void identificadorRepetidoEnElFicheroSeIndicaConElPrimerRegistro() {
        List<String> errors = validator.validate(List.of(
                record("VFU-1", "API", "CRITICA", "ABIERTA"),
                record("VFU-2", "API", "CRITICA", "ABIERTA"),
                record("VFU-1", "API", "CRITICA", "ABIERTA")), assets("API"), Set.of());
        assertEquals(1, errors.size(), errors.toString());
        assertTrue(errors.get(0).startsWith("Registro 3: identifier: VFU-1 está repetido"), errors.get(0));
        assertTrue(errors.get(0).contains("registro 1"), errors.get(0));
    }

    @Test
    void identificadorQueYaExisteEnLaBaseDeDatos() {
        List<String> errors = validator.validate(List.of(record("VFU-1", "API", "CRITICA", "ABIERTA")),
                assets("API"), Set.of("VFU-1"));
        assertEquals(List.of("Registro 1: identifier: VFU-1 ya existe en la base de datos"), errors);
    }

    @Test
    void elNombreDelActivoNoDistingueMayusculas() {
        List<String> errors = validator.validate(List.of(record("VFU-1", "  api de PAGOS ", "CRITICA", "ABIERTA")),
                assets("API de pagos"), Set.of());
        assertTrue(errors.isEmpty(), errors.toString());
    }

    @Test
    void activoDesactivadoSeRechaza() {
        Map<String, Asset> assets = assets("API");
        assets.values().forEach(a -> a.setStatus(AssetStatus.INACTIVE));
        List<String> errors = validator.validate(List.of(record("VFU-1", "API", "CRITICA", "ABIERTA")), assets, Set.of());
        assertTrue(errors.get(0).contains("está desactivado"), errors.toString());
    }

    @Test
    void severidadInexistenteSeInformaUnaSolaVez() {
        List<String> errors = validator.validate(List.of(record("VFU-1", "API", "GRAVISIMA", "ABIERTA")),
                assets("API"), Set.of());
        assertEquals(1, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("severity: valor no válido 'GRAVISIMA'"), errors.get(0));
    }
}
