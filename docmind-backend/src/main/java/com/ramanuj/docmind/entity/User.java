
package com.ramanuj.docmind.entity;

import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 255)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false, unique = true, length = 255)
    private String email;
    @OneToMany(mappedBy = "user",
            cascade = CascadeType.ALL,
            orphanRemoval = true)
    private Set<DocumentMetadata> documentMetadataSet =
            new LinkedHashSet<>();


	public User() {}

	public User(Long id, String username, String password, Role role, String email, Set<DocumentMetadata> documentMetadataSet) {
		this.id = id;
		this.username = username;
		this.password = password;
		this.role = role;
		this.email = email;
		this.documentMetadataSet = documentMetadataSet;
	}

	public Long getId() {
		return id;
	}

	public String getUsername() {
		return username;
	}

	public String getPassword() {
		return password;
	}

	public Role getRole() {
		return role;
	}

	public String getEmail() {
		return email;
	}

	public Set<DocumentMetadata> getDocumentMetadataSet() {
		return documentMetadataSet;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public void setRole(Role role) {
		this.role = role;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public void setDocumentMetadataSet(Set<DocumentMetadata> documentMetadataSet) {
		this.documentMetadataSet = documentMetadataSet;
	}

	public static UserBuilder builder() {
		return new UserBuilder();
	}

	public static class UserBuilder {
		private Long id;
		private String username;
		private String password;
		private Role role;
		private String email;
		private Set<DocumentMetadata> documentMetadataSet = new LinkedHashSet<>();
		public UserBuilder id(Long id) {
			this.id = id;
			return this;
		}
		public UserBuilder username(String username) {
			this.username = username;
			return this;
		}
		public UserBuilder password(String password) {
			this.password = password;
			return this;
		}
		public UserBuilder role(Role role) {
			this.role = role;
			return this;
		}
		public UserBuilder email(String email) {
			this.email = email;
			return this;
		}
		public UserBuilder documentMetadataSet(Set<DocumentMetadata> documentMetadataSet) {
			this.documentMetadataSet = documentMetadataSet;
			return this;
		}
		public User build() {
			return new User(this.id, this.username, this.password, this.role, this.email, this.documentMetadataSet);
		}
	}
}
