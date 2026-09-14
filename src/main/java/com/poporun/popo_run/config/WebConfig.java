package com.poporun.popo_run.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    // /docs → 읽기용 API 명세 페이지 (static/docs/index.html)
    // 디렉토리 경로는 정적 리소스로 자동 매칭되지 않아 index.html로 포워딩
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/docs").setViewName("forward:/docs/index.html");
        registry.addViewController("/docs/").setViewName("forward:/docs/index.html");
        // /backoffice → 공지·이벤트 관리 화면 (static/backoffice/index.html)
        registry.addViewController("/backoffice").setViewName("forward:/backoffice/index.html");
        registry.addViewController("/backoffice/").setViewName("forward:/backoffice/index.html");
        // /notice → 공지·이벤트 본문 뷰 페이지 (static/notice/index.html), 앱이 WebView로 연다
        registry.addViewController("/notice").setViewName("forward:/notice/index.html");
        registry.addViewController("/notice/").setViewName("forward:/notice/index.html");
        // /withdraw → 회원 탈퇴 페이지 (static/withdraw/index.html), 스토어 제출용 계정 삭제 URL
        registry.addViewController("/withdraw").setViewName("forward:/withdraw/index.html");
        registry.addViewController("/withdraw/").setViewName("forward:/withdraw/index.html");
        // /legal → 약관·개인정보 처리방침 (static/legal/index.html), 로그인 없이 열람. 스토어 심사·앱 동의화면 링크용
        //   탭 딥링크: /legal?doc=privacy | location | terms
        registry.addViewController("/legal").setViewName("forward:/legal/index.html");
        registry.addViewController("/legal/").setViewName("forward:/legal/index.html");
        // /support → 고객지원(문의 이메일·전화) 페이지 (static/support/index.html), App Store Support URL용
        registry.addViewController("/support").setViewName("forward:/support/index.html");
        registry.addViewController("/support/").setViewName("forward:/support/index.html");
    }
}
