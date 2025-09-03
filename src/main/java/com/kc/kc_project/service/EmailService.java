package com.kc.kc_project.service;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender javaMailSender;

    public void sendInquiryEmail(String author, String fromEmail, String title, String content, List<MultipartFile> files) throws Exception {
        MimeMessage mimeMessage = javaMailSender.createMimeMessage();
        // MimeMessageHelper를 true로 설정하면 멀티파트(파일 첨부) 메시지를 만들 수 있습니다.
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

        // 1. 메일 수신자 설정
        helper.setTo("jhj202510@smsoft.kr");

        // 2. 메일 제목 설정
        helper.setSubject("[1:1 문의] " + title);

        // 3. 메일 내용 설정 (HTML 형식)
        String htmlContent = "<h3>1:1 문의가 도착했습니다.</h3>"
                + "<p><strong>작성자:</strong> " + author + "</p>"
                + "<p><strong>이메일:</strong> " + fromEmail + "</p>"
                + "<hr>"
                + "<p>" + content.replaceAll("\n", "<br>") + "</p>";
        helper.setText(htmlContent, true);

        // 4. 첨부파일 추가
        if (files != null && !files.isEmpty()) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    // 파일명과 실제 파일 데이터를 ByteArrayResource로 감싸서 추가
                    helper.addAttachment(file.getOriginalFilename(), new ByteArrayResource(file.getBytes()));
                }
            }
        }

        // 5. 메일 발송
        javaMailSender.send(mimeMessage);
    }
}