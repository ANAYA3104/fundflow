package com.fundflow.reconciliation;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

/** One uploaded bank statement file. */
@Entity
public class BankStatement {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long fundId;

	private String fileName;

	private Instant uploadedAt;

	@OneToMany(mappedBy = "bankStatement")
	@OrderBy("id")
	private List<BankTransaction> transactions = new ArrayList<>();

	protected BankStatement() {
		// Required by JPA
	}

	BankStatement(Long fundId, String fileName, Instant uploadedAt) {
		this.fundId = fundId;
		this.fileName = fileName;
		this.uploadedAt = uploadedAt;
	}

	public Long getId() {
		return id;
	}

	public Long getFundId() {
		return fundId;
	}

	public String getFileName() {
		return fileName;
	}

	public Instant getUploadedAt() {
		return uploadedAt;
	}

	public List<BankTransaction> getTransactions() {
		return transactions;
	}

}
