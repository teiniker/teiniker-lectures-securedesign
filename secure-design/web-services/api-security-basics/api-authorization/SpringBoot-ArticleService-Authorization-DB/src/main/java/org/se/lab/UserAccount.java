package org.se.lab;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name="user_account")
public class UserAccount implements Serializable
{
    private static final long serialVersionUID = 1L;

    UserAccount()
    {
    }


    @Id
    @Column(name="ID")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    public Long getId()
    {
        return this.id;
    }


    @Column(name="USERNAME", unique = true, nullable = false)
    private String username;
    public String getUsername()
    {
        return username;
    }


    // BCrypt hash of the password (never the plaintext password)
    @Column(name="PASSWORD", nullable = false)
    private String password;
    public String getPassword()
    {
        return password;
    }


    @Column(name="ROLE", nullable = false)
    private String role;
    public String getRole()
    {
        return role;
    }


    /*
     * Object methods
     */
    @Override
    public String toString()
    {
        // Don't include the password hash
        return getId() + "," + getUsername() + "," + getRole();
    }

    @Override
    public boolean equals(Object o)
    {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserAccount user = (UserAccount) o;
        return Objects.equals(id, user.id);
    }

    @Override
    public int hashCode()
    {
        return Objects.hash(id);
    }
}
