package hn.unah.hotelvistamar.service;

import hn.unah.hotelvistamar.dto.ClienteForm;
import hn.unah.hotelvistamar.model.Cliente;
import hn.unah.hotelvistamar.model.Pais;
import hn.unah.hotelvistamar.model.TipoDocumento;
import hn.unah.hotelvistamar.repository.ClienteRepository;
import hn.unah.hotelvistamar.repository.PaisRepository;
import hn.unah.hotelvistamar.repository.TipoDocumentoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Registro de clientes (RF-04): un solo registro por persona, identificado por su documento. */
@Service
public class ClienteService {

    private final ClienteRepository clientes;
    private final TipoDocumentoRepository tiposDoc;
    private final PaisRepository paises;
    private final JdbcTemplate jdbc;
    private final BitacoraService bitacora;
    private final SesionService sesion;

    public ClienteService(ClienteRepository clientes, TipoDocumentoRepository tiposDoc, PaisRepository paises,
                          JdbcTemplate jdbc, BitacoraService bitacora, SesionService sesion) {
        this.clientes = clientes;
        this.tiposDoc = tiposDoc;
        this.paises = paises;
        this.jdbc = jdbc;
        this.bitacora = bitacora;
        this.sesion = sesion;
    }

    public Page<Cliente> buscar(String q, int pagina) {
        String filtro = Textos.limpiar(q);
        return clientes.buscar(filtro, PageRequest.of(Math.max(pagina, 0), 10, Sort.by("apellido", "nombre")));
    }

    public List<TipoDocumento> tiposDocumento() {
        return tiposDoc.findAll();
    }

    public List<Pais> paises() {
        return paises.findAll(Sort.by("nombre"));
    }

    public Cliente buscarPorId(Integer id) {
        return clientes.findById(id).orElseThrow(() -> new ReglaNegocioException("El cliente no existe."));
    }

    public ClienteForm aFormulario(Cliente c) {
        ClienteForm f = new ClienteForm();
        f.setId(c.getId());
        f.setIdTipoDoc(c.getTipoDocumento().getId());
        f.setNumeroDocumento(c.getNumeroDocumento());
        f.setIdPais(c.getPais().getId());
        f.setNombre(c.getNombre());
        f.setApellido(c.getApellido());
        f.setTelefono(c.getTelefono());
        f.setCorreo(c.getCorreo());
        f.setRtn(c.getRtn());
        return f;
    }

    @Transactional
    public Cliente guardar(ClienteForm f) {
        boolean nuevo = f.getId() == null;
        TipoDocumento tipo = tiposDoc.findById(f.getIdTipoDoc())
                .orElseThrow(() -> new ReglaNegocioException("idTipoDoc", "Seleccione un tipo de documento válido."));
        Pais pais = paises.findById(f.getIdPais())
                .orElseThrow(() -> new ReglaNegocioException("idPais", "Seleccione una nacionalidad válida."));
        String documento = normalizarDocumento(tipo, f.getNumeroDocumento());

        clientes.findByTipoDocumento_IdAndNumeroDocumento(tipo.getId(), documento).ifPresent(otro -> {
            if (nuevo || !otro.getId().equals(f.getId()))
                throw new ReglaNegocioException("numeroDocumento",
                        "Ya existe un cliente con ese documento: " + otro.getNombreCompleto() + ".");
        });

        Cliente c = nuevo ? new Cliente() : buscarPorId(f.getId());
        c.setTipoDocumento(tipo);
        c.setNumeroDocumento(documento);
        c.setPais(pais);
        c.setNombre(Textos.limpiar(f.getNombre()));
        c.setApellido(Textos.limpiar(f.getApellido()));
        c.setTelefono(Textos.limpiar(f.getTelefono()));
        c.setCorreo(Textos.vacio(f.getCorreo()) ? null : f.getCorreo().trim().toLowerCase());
        c.setRtn(Textos.vacio(f.getRtn()) ? null : f.getRtn().trim());
        c = clientes.save(c);
        bitacora.registrar(sesion.idUsuarioActual(), nuevo ? "CREAR" : "MODIFICAR", "cliente", c.getId(),
                (nuevo ? "Cliente registrado: " : "Cliente modificado: ") + c.getNombreCompleto());
        return c;
    }

    /** Solo se elimina un cliente sin reservaciones, eventos ni facturas (RNF-11). */
    @Transactional
    public void eliminar(Integer id) {
        Cliente c = buscarPorId(id);
        Integer movimientos = jdbc.queryForObject("""
                SELECT (SELECT COUNT(*) FROM reservacion WHERE id_cliente = ?)
                     + (SELECT COUNT(*) FROM reservacion_salon WHERE id_cliente = ?)
                     + (SELECT COUNT(*) FROM factura WHERE id_cliente = ?)""", Integer.class, id, id, id);
        if (movimientos != null && movimientos > 0) {
            throw new ReglaNegocioException("No se puede eliminar a " + c.getNombreCompleto()
                    + " porque tiene reservaciones, eventos o facturas registradas.");
        }
        clientes.delete(c);
        bitacora.registrar(sesion.idUsuarioActual(), "ELIMINAR", "cliente", id, "Cliente eliminado: " + c.getNombreCompleto());
    }

    /**
     * DNI hondureño: 13 dígitos, se guarda como 0601-1990-01234.
     * Pasaporte y carné: de 5 a 20 letras o números, en mayúsculas.
     */
    static String normalizarDocumento(TipoDocumento tipo, String numero) {
        String n = numero == null ? "" : numero.trim().toUpperCase();
        if (TipoDocumento.DNI.equalsIgnoreCase(tipo.getNombre())) {
            String digitos = n.replaceAll("[\\s-]", "");
            if (!digitos.matches("\\d{13}"))
                throw new ReglaNegocioException("numeroDocumento", "El DNI debe tener 13 dígitos, por ejemplo 0601-1990-01234.");
            return digitos.substring(0, 4) + "-" + digitos.substring(4, 8) + "-" + digitos.substring(8);
        }
        String limpio = n.replaceAll("[\\s-]", "");
        if (!limpio.matches("[A-Z0-9]{5,20}"))
            throw new ReglaNegocioException("numeroDocumento", "El documento debe tener entre 5 y 20 letras o números.");
        return limpio;
    }
}
