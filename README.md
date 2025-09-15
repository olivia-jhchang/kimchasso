코드관리 허브입니다.
로컬실행 필요하시다면
application.properties 파일에서
server.address=
server.port=
해당부분 주석/제거 해주세요

이메일 발송설정은 현재
jejj1109@gmail.com (제 개인이메일)
수신설정은
jhj202510@smsoft.kr (회사이메일)
사용중에 있습니다. 각각 설정 필요하시다면
application.properties 파일에서
gmail smtp 설정해주시고

main.java 아래
com.kc.kc_project.service.EmailService
에서 메일 수신자 설정해주세요

데이터베이스 mariadb jdbc사용하여 연결중에 있습니다.
2025_09_15.sql 파일 첨부합니다.
db참조하는 페이지의경우 로컬 테스트에는 db설정및 세팅후에 접근이 가능합니다
application.properties 내부
spring.datasource.url=
spring.datasource.username=
spring.datasource.password=
해당 부분 개발환경에 맞게 조절해주세요

