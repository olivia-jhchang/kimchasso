package com.kc.kc_project.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;


@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender javaMailSender;
    Logger log = LoggerFactory.getLogger(EmailService.class);

    public void sendInquiryEmail(String author, String fromEmail, String title, String content, List<MultipartFile> files) throws Exception {
        MimeMessage mimeMessage = javaMailSender.createMimeMessage();
        // MimeMessageHelper를 true로 설정하면 멀티파트(파일 첨부) 메시지를 만들 수 있습니다.
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String formattedDate = now.format(formatter);

        // 1. 메일 수신자 설정
        helper.setTo("jhj202510@smsoft.kr");

        // 2. 메일 제목 설정
        String subject = String.format("%s [김치바우처플랫폼] 1:1문의가 등록되었습니다. (%s)", fromEmail, formattedDate);
        helper.setSubject(subject);

        // 3. 메일 내용 설정 (HTML 형식)
        String htmlContent = buildAdminInquiryEmailHtml(author, fromEmail, title, content);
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

    private String buildAdminInquiryEmailHtml(String author, String email, String title, String content) {
        String formattedContent = content.replaceAll("\n", "<br>");

        return "<html><body style='font-family: Arial, sans-serif; line-height: 1.6; color: #333;'>"
                + "<h2>1:1 문의가 도착했습니다.</h2>"
                + "<div style='border: 1px solid #ddd; padding: 20px; margin-top: 20px; border-radius: 8px; background-color: #f9f9f9;'>"
                + "<p><strong>제목:</strong> " + title + "</p>"
                + "<p><strong>이메일:</strong> " + email + "</p>"
                + "<p><strong>작성자:</strong> " + author + "</p>"
                + "<p><strong>내용:</strong></p>"
                + "<p style='white-space: pre-wrap; word-wrap: break-word;'>" + formattedContent + "</p>"
                + "</div>"
                + "<div style='margin-top: 30px; text-align: left;'>"
                // mailto 링크를 사용하여 클릭 시 해당 이메일로 답장 창을 엽니다.
                + "<a href='mailto:" + email + "' style='background-color: #28a745; color: white; padding: 12px 25px; text-decoration: none; border-radius: 5px; font-size: 16px; font-weight: bold;'>답장하기</a>"
                + "</div>"
                + "</body></html>";
    }

    public void sendInquiryConfirmationToUser(String author, String toEmail, String title, String content) {
        try {
            // 현재 시간을 포맷에 맞게 생성
            LocalDateTime now = LocalDateTime.now();
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            String formattedDate = now.format(formatter);
            // 이메일 제목 설정
            String subject = "[김치바우처플랫폼] 1:1문의 등록 안내";

            // 이메일 내용(HTML) 생성
            String htmlContent = buildInquiryConfirmationHtml(author, toEmail, title, content, formattedDate);

            MimeMessage mimeMessage = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "UTF-8");

            helper.setTo(toEmail);               // 수신자 이메일
            helper.setSubject(subject);          // 이메일 제목
            helper.setText(htmlContent, true);   // true: HTML 형식으로 발송

            javaMailSender.send(mimeMessage);
            log.info("사용자에게 1:1 문의 등록 안내 메일 발송 성공: {}", toEmail);

        } catch (MessagingException e) {
            log.error("사용자에게 1:1 문의 등록 안내 메일 발송 실패: {}", toEmail, e);
        }
    }

    private String buildInquiryConfirmationHtml(String author, String email, String title, String content, String formattedDate) {
        // DB에 저장된 내용의 줄바꿈(\n)을 HTML의 줄바꿈(<br>)으로 변경
        String formattedContent = content.replaceAll("\n", "<br>");

        return "<html><body style='font-family: Arial, sans-serif; line-height: 1.6; color: #333;'>"
                + "<h2>안녕하세요, " + author + "님. 김치바우처 플랫폼 관리자입니다.</h2>"
                + "<p>" + formattedDate + " 등록하신 1:1문의 사항은 접수되었으며, 담당자 확인 후 순차적으로 답변드리겠습니다.</p>"
                + "<p>문의가 많을 시 답변이 다소 늦어질 수 있는 점 양해부탁드립니다.<br>감사합니다.</p>"
                + "<hr style='border: 0; border-top: 1px solid #eee;'>"
                // 문의 내용 박스
                + "<div style='border: 1px solid #ddd; padding: 20px; margin-top: 20px; border-radius: 8px; background-color: #f9f9f9;'>"
                + "<h3 style='margin-top: 0; color: #0056b3;'>1:1 문의 내용</h3>"
                + "<p><strong>제목:</strong> " + title + "</p>"
                + "<p><strong>이메일:</strong> " + email + "</p>"
                + "<p><strong>작성자:</strong> " + author + "</p>"
                + "<p><strong>내용:</strong></p>"
                + "<p style='white-space: pre-wrap; word-wrap: break-word;'>" + formattedContent + "</p>"
                + "</div>"
                // 플랫폼 바로가기 버튼
                + "<div style='margin-top: 30px; text-align: center;'>"
                + "<a href='http://10.150.201.53:8080/' style='background-color: #007bff; color: white; padding: 15px 30px; text-decoration: none; border-radius: 5px; font-size: 16px; font-weight: bold;'>플랫폼 바로가기</a>"
                + "</div>"
                + "</body></html>";
    }
}