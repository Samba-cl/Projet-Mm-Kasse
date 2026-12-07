package com.edumanage.dao;

import com.edumanage.config.Database;
import com.edumanage.model.Formation;
import java.sql.*;
import java.util.*;

public class FormationDAO {
    public record Programme(Formation formation, List<String> modules) {
        public Programme {
            modules = List.copyOf(modules);
        }
    }

    public List<Programme> programmes() throws SQLException {
        String sql = """
                SELECT f.id, f.nom, f.description, f.duree_heures, f.prix, f.capacite, catalog_modules.nom AS module_nom
                FROM formations f
                LEFT JOIN (
                    -- Matières des cohortes de la formation (table unique « matieres »)
                    SELECT DISTINCT c.formation_id, s.nom
                    FROM cohortes c
                    JOIN matieres s ON s.cohort_id = c.id
                ) catalog_modules ON catalog_modules.formation_id = f.id
                ORDER BY f.nom, f.id, catalog_modules.nom
                """;
        Map<Integer, Formation> formations = new LinkedHashMap<>();
        Map<Integer, List<String>> modules = new HashMap<>();
        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                int id = result.getInt("id");
                if (!formations.containsKey(id)) {
                    formations.put(id, new Formation(id, result.getString("nom"),
                            result.getString("description"), result.getDouble("duree_heures"),
                            result.getDouble("prix"), result.getObject("capacite", Integer.class)));
                }
                String module = result.getString("module_nom");
                if (module != null && !module.isBlank()) {
                    modules.computeIfAbsent(id, key -> new ArrayList<>()).add(module);
                }
            }
        }
        return formations.values().stream()
                .map(formation -> new Programme(formation, modules.getOrDefault(formation.id(), List.of())))
                .toList();
    }

    public List<Formation> search(String term) throws SQLException {
        String sql="SELECT id,nom,description,duree_heures,prix,capacite FROM formations WHERE nom LIKE ? OR description LIKE ? ORDER BY nom";
        String t="%"+(term==null?"":term.trim())+"%"; List<Formation> out=new ArrayList<>();
        try(Connection c=Database.getConnection(); PreparedStatement ps=c.prepareStatement(sql)){
            ps.setString(1,t); ps.setString(2,t);
            try(ResultSet r=ps.executeQuery()){
                while(r.next()) out.add(new Formation(r.getInt(1),r.getString(2),r.getString(3),r.getDouble(4),r.getDouble(5),
                        r.getObject(6, Integer.class)));
            }
        }
        return out;
    }
    public void save(Formation f) throws SQLException {
        String sql=f.id()==0
            ? "INSERT INTO formations(nom,description,duree_heures,prix,capacite) VALUES(?,?,?,?,?)"
            : "UPDATE formations SET nom=?,description=?,duree_heures=?,prix=?,capacite=? WHERE id=?";
        try(Connection c=Database.getConnection(); PreparedStatement p=c.prepareStatement(sql)){
            p.setString(1,f.nom()); p.setString(2,f.description()); p.setDouble(3,f.dureeHeures()); p.setBigDecimal(4,java.math.BigDecimal.valueOf(f.prix()));
            if(f.capacite()==null) p.setNull(5,Types.INTEGER); else p.setInt(5,f.capacite());
            if(f.id()!=0)p.setInt(6,f.id());
            p.executeUpdate();
        }
    }

    /**
     * Statuts qui occupent une place dans une formation : candidature acceptée,
     * payée, transmise à l'administrateur ou inscrite.
     */
    public static final String STATUTS_OCCUPANT_UNE_PLACE = "('VALIDEE','PAYEE','TRANSMISE','INSCRITE')";

    /** Nombre de places déjà occupées dans la formation. */
    public int placesOccupees(int formationId) throws SQLException {
        try (Connection c = Database.getConnection()) {
            return placesOccupees(c, formationId);
        }
    }

    static int placesOccupees(Connection c, int formationId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM apprenants WHERE formation_id = ? AND statut_inscription IN "
                + STATUTS_OCCUPANT_UNE_PLACE;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, formationId);
            try (ResultSet r = ps.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        }
    }

    /** Capacité de la formation ({@code null} = illimitée). */
    public Integer capacite(int formationId) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT capacite FROM formations WHERE id = ?")) {
            ps.setInt(1, formationId);
            try (ResultSet r = ps.executeQuery()) {
                return r.next() ? r.getObject(1, Integer.class) : null;
            }
        }
    }
    public void delete(int id) throws SQLException {
        try(Connection c=Database.getConnection(); PreparedStatement p=c.prepareStatement("DELETE FROM formations WHERE id=?")){
            p.setInt(1,id); p.executeUpdate();
        }
    }
}
