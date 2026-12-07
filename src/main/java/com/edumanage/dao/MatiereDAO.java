package com.edumanage.dao;

import com.edumanage.config.Database;
import com.edumanage.model.Matiere;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MatiereDAO {

    public List<Matiere> findAll() throws SQLException {

        String sql = """
            SELECT id, nom, description
            FROM matieres
            ORDER BY nom
            """;

        List<Matiere> matieres = new ArrayList<>();

        try (
            Connection c = Database.getConnection();
            PreparedStatement ps = c.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {

                matieres.add(
                    new Matiere(
                        rs.getInt("id"),
                        rs.getString("nom"),
                        rs.getString("description")
                    )
                );
            }
        }

        return matieres;
    }
}
