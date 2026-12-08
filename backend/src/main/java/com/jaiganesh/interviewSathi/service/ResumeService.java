package com.jaiganesh.interviewSathi.service;

import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.jaiganesh.interviewSathi.dtos.ResumeResponse;
import com.jaiganesh.interviewSathi.exception.InvalidCredentialsException;
import com.jaiganesh.interviewSathi.exception.InvalidFileException;
import com.jaiganesh.interviewSathi.model.Resume;
import com.jaiganesh.interviewSathi.model.User;
import com.jaiganesh.interviewSathi.repo.ResumeRepository;
import com.jaiganesh.interviewSathi.repo.UserRepository;

import io.jsonwebtoken.io.IOException;
import jakarta.transaction.Transactional;

@Service
public class ResumeService {

	private static final long MAX_BYTES = 2 * 1024 * 1024;
	private static final int MAX_TEXT_CHARS = 20_000;
	
	private final ResumeRepository resume;
	private final UserRepository users;
	public ResumeService(ResumeRepository resume, UserRepository users) {
		super();
		this.resume = resume;
		this.users = users;
	}
	
	@Transactional
	public ResumeResponse upload(String email, MultipartFile file) {
		if(file.isEmpty()) throw new InvalidFileException("Please choose a file");
		if(file.getSize() > MAX_BYTES) throw new InvalidFileException("File must be under 2 MB");
		 
		byte[] bytes;
		try {
			bytes = file.getBytes();
		} catch( IOException | java.io.IOException e) {
			throw new InvalidFileException("Could not read the file");
		}
		if(!looksLikePdf(bytes)) throw new InvalidFileException("Only PDF files are supported");
		
		String text = extractText(bytes);
		if(text.isBlank()) {
			throw new InvalidFileException("No text found. Scanned or image-only PDFs are not supported yet");
		}
		 if (text.length() > MAX_TEXT_CHARS) text = text.substring(0, MAX_TEXT_CHARS);

	        User user = users.findByEmailId(email)
	                .orElseThrow(() -> new InvalidCredentialsException("User not found"));

	        Resume r = new Resume();
	        r.setUser(user);
	        r.setFileName(cleanName(file.getOriginalFilename()));
	        r.setExtractedText(text);
	        r = resume.save(r);
	        return toResponse(r);
	    }

	    public List<ResumeResponse> listMine(String email) {
	        User user = users.findByEmailId(email)
	                .orElseThrow(() -> new InvalidCredentialsException("User not found"));
	        return resume.findByUser_UserIdOrderByCreatedAtDesc(user.getUserId())
	                .stream().map(this::toResponse).toList();
	    }

	    private boolean looksLikePdf(byte[] b) {
	        return b.length > 4 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F';
	    }

	    private String extractText(byte[] bytes) {
	        try (PDDocument doc = Loader.loadPDF(bytes)) {
	            return new PDFTextStripper().getText(doc)
	                    .replace("\r", "").replaceAll("\\n{3,}", "\n\n").trim();
	        } catch (IOException | java.io.IOException e) {
	            throw new InvalidFileException("Could not read this PDF. It may be damaged or password protected");
	        }
	    }

	    private String cleanName(String name) {
	        if (name == null || name.isBlank()) return "resume.pdf";
	        return name.length() > 200 ? name.substring(0, 200) : name;
	    }

	    private ResumeResponse toResponse(Resume r) {
	        return new ResumeResponse(r.getResumeId(), r.getFileName(),
	                r.getExtractedText().length(), r.getCreatedAt());
	    }
}
