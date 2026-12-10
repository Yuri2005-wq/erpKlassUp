// util/Tx.java
package org.erpklassup.erpklassup.util;

import org.erpklassup.erpklassup.Database;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Exécute un bloc de code dans UNE transaction JDBC (une seule connexion,
 * un seul commit). La même Connection est passée à tous les DAO impliqués,
 * de sorte que les verrous SELECT ... FOR UPDATE tiennent sur toute l'opération.
 */
public final class Tx {

    @FunctionalInterface
    public interface Travail<T> {
        T executer(Connection conn) throws Exception;
    }

    private Tx() {
    }

    public static <T> T executer(Travail<T> travail) {
        Connection conn = null;
        try {
            conn = Database.getConnexion();
            conn.setAutoCommit(false);

            T resultat = travail.executer(conn);

            conn.commit();
            return resultat;

        } catch (Exception e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    System.err.println("Rollback impossible : " + ex.getMessage());
                }
            }
            if (e instanceof RuntimeException re) {
                throw re;
            }
            throw new RuntimeException(e.getMessage(), e);

        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close(); // rendu au pool
                } catch (SQLException ignore) {
                }
            }
        }
    }
}