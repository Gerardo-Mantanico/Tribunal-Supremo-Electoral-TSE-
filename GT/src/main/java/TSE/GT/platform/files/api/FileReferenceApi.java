package TSE.GT.platform.files.api;

import TSE.GT.platform.files.domain.StoredFile;

import java.util.UUID;

/** Contrato para que los módulos validen un archivo referenciado sin acceder al repositorio de archivos. */
public interface FileReferenceApi {
    StoredFile requireById(UUID fileId);

    /** Falla con IllegalArgumentException si el archivo no existe, no es del tipo esperado o es de otra persona. */
    void requireOwned(UUID fileId, String kind, String owner);
}
