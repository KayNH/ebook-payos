package com.ebook.ebookpayos.controller;

import com.ebook.ebookpayos.modal.Ebook;
import com.ebook.ebookpayos.repository.EbookRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class EbookController {
    @Autowired
    private EbookRepository ebookRepository;

}
