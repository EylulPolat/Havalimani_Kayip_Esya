import java.sql.*;
import java.util.*;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class Db {
    final Connection c;
    Db(Connection c) { this.c = c; }

    PreparedStatement statement(String sql, Object... args) throws SQLException {
        PreparedStatement p = c.prepareStatement(sql);
        for (int i=0; i<args.length; i++) p.setObject(i+1,args[i]);
        return p;
    }
    int change(String sql, Object... args) throws SQLException {
        try (var p = statement(sql,args)) { return p.executeUpdate(); }
    }
    List<Object[]> rows(String sql, Object... args) throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        try (var p = statement(sql,args); var r=p.executeQuery()) {
            int n=r.getMetaData().getColumnCount();
            while (r.next()) {
                Object[] row=new Object[n];
                for(int i=0;i<n;i++) row[i]=r.getObject(i+1);
                rows.add(row);
            }
        }
        return rows;
    }
    static byte[] derive(char[] password, byte[] salt) throws GeneralSecurityException {
        var spec = new PBEKeySpec(password,salt,310000,256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }
    static String hash(char[] password) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        var encoder=Base64.getEncoder();
        return "p2$"+encoder.encodeToString(salt)+"$"+encoder.encodeToString(derive(password,salt));
    }
    static boolean matches(char[] password,String encoded) throws GeneralSecurityException {
        String[] parts=encoded.split("\\$",-1);
        if(parts.length!=3 || !parts[0].equals("p2")) return false;
        try {
            var decoder=Base64.getDecoder();
            return MessageDigest.isEqual(derive(password,decoder.decode(parts[1])),decoder.decode(parts[2]));
        } catch(IllegalArgumentException ex) { return false; }
    }
}
