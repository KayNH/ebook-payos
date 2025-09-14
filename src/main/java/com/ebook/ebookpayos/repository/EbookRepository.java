package com.ebook.ebookpayos.repository;

import com.ebook.ebookpayos.modal.Ebook;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EbookRepository extends JpaRepository<Ebook, Long> {
}
