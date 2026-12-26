package com.fundflow.fund;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A private equity fund that investors commit money to. */
@Entity
public class Fund {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String name;

	private int vintageYear;

	protected Fund() {
		// Required by JPA
	}

	public Fund(String name, int vintageYear) {
		this.name = name;
		this.vintageYear = vintageYear;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public int getVintageYear() {
		return vintageYear;
	}

}
