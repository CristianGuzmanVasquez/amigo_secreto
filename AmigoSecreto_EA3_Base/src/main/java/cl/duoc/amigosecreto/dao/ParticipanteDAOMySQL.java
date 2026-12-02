package cl.duoc.amigosecreto.dao;

import cl.duoc.amigosecreto.conexion.ConexionBD;
import cl.duoc.amigosecreto.model.Adulto;
import cl.duoc.amigosecreto.model.Nino;
import cl.duoc.amigosecreto.model.Participante;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ParticipanteDAOMySQL implements ParticipanteDAO {

    private static final int TIPO_ADULTO = 1;
    private static final int TIPO_NINO = 2;

    @Override
    public List<Participante> obtenerTodos() throws PersistenciaException {
        String sql = "SELECT id, id_tipo, nombre, edad, sugerencia_regalo, "
                + "trabajador_activo, nombre_tutor, id_amigo_secreto "
                + "FROM participante ORDER BY id";

        List<Participante> lista = new ArrayList<>();

        try (Connection conn = ConexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("id");
                int idTipo = rs.getInt("id_tipo");
                String nombre = rs.getString("nombre");
                int edad = rs.getInt("edad");
                String sugerencia = rs.getString("sugerencia_regalo");

                int idAmigoSecreto = rs.getInt("id_amigo_secreto");
                if (rs.wasNull()) {
                    idAmigoSecreto = 0;
                }

                Participante participante;
                if (idTipo == TIPO_ADULTO) {
                    boolean trabajadorActivo = rs.getBoolean("trabajador_activo");
                    participante = new Adulto(nombre, edad, sugerencia, trabajadorActivo);
                } else if (idTipo == TIPO_NINO) {
                    String nombreTutor = rs.getString("nombre_tutor");
                    participante = new Nino(nombre, edad, sugerencia, nombreTutor);
                } else {
                    throw new PersistenciaException("Tipo de participante desconocido: " + idTipo);
                }

                participante.setId(id);
                participante.setIdAmigoSecreto(idAmigoSecreto);
                lista.add(participante);
            }

        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible obtener los participantes.", e);
        }

        return lista;
    }

    @Override
    public void insertar(Participante participante) throws PersistenciaException {
        String sql = "INSERT INTO participante "
                + "(id_tipo, nombre, edad, sugerencia_regalo, trabajador_activo, nombre_tutor, id_amigo_secreto) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = ConexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            cargarParametros(ps, participante);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    participante.setId(rs.getInt(1));
                }
            }

        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible registrar el participante.", e);
        }
    }

    @Override
    public void actualizar(Participante participante) throws PersistenciaException {
        String sql = "UPDATE participante SET "
                + "id_tipo = ?, nombre = ?, edad = ?, sugerencia_regalo = ?, "
                + "trabajador_activo = ?, nombre_tutor = ?, id_amigo_secreto = ? "
                + "WHERE id = ?";

        try (Connection conn = ConexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            cargarParametros(ps, participante);
            ps.setInt(8, participante.getId());
            ps.executeUpdate();

        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible actualizar el participante.", e);
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        String sql = "DELETE FROM participante WHERE id = ?";

        try (Connection conn = ConexionBD.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ps.executeUpdate();

        } catch (SQLException e) {
            throw new PersistenciaException("No fue posible eliminar el participante.", e);
        }
    }

    private void cargarParametros(PreparedStatement ps, Participante participante)
            throws SQLException, PersistenciaException {

        if (participante instanceof Adulto adulto) {
            ps.setInt(1, TIPO_ADULTO);
            ps.setBoolean(5, adulto.isTrabajadorActivo());
            ps.setNull(6, Types.VARCHAR);
        } else if (participante instanceof Nino nino) {
            ps.setInt(1, TIPO_NINO);
            ps.setNull(5, Types.BOOLEAN);
            ps.setString(6, nino.getNombreTutor());
        } else {
            throw new PersistenciaException("Tipo de participante no soportado.");
        }

        ps.setString(2, participante.getNombre());
        ps.setInt(3, participante.getEdad());

        String sugerencia = participante.getSugerenciaRegalo();
        if (sugerencia == null || sugerencia.isBlank()) {
            ps.setNull(4, Types.VARCHAR);
        } else {
            ps.setString(4, sugerencia);
        }

        int idAmigoSecreto = participante.getIdAmigoSecreto();
        if (idAmigoSecreto == 0) {
            ps.setNull(7, Types.INTEGER);
        } else {
            ps.setInt(7, idAmigoSecreto);
        }
    }
}