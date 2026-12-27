<#import "source_set_selector.ftl" as source_set_selector>
<#macro display>
    <header class="navigation theme-dark" id="navigation-wrapper" role="banner">
        <@template_cmd name="pathToRoot">
            <a class="library-name--link" href="${pathToRoot}index.html" tabindex="1">
                <@template_cmd name="projectName">
                    ${projectName}
                </@template_cmd>
            </a>
        </@template_cmd>
        <button class="navigation-controls--btn navigation-controls--btn_toc ui-kit_mobile-only" id="toc-toggle"
                type="button">Toggle table of contents
        </button>
        <div class="navigation-controls--break ui-kit_mobile-only"></div>
        <div class="library-version" id="library-version">
            <#-- This can be handled by the versioning plugin -->
            <@version/>
        </div>
        <div class="navigation-controls">
            <@source_set_selector.display/>
            <#if homepageLink?has_content>
                <a class="omnia-topnav__link" id="homepage-link" href="${homepageLink}">
                    <span class="material-symbols-outlined omnia-topnav__icon" aria-hidden="true">menu_book</span>
                    <span>Docs</span>
                </a>
                <a class="omnia-topnav__link" href="${homepageLink}coverage/">
                    <span class="material-symbols-outlined omnia-topnav__icon" aria-hidden="true">fact_check</span>
                    <span>Coverage</span>
                </a>
            </#if>
            <a class="omnia-topnav__link" href="https://github.com/esn-cy/omnia-kmp" target="_blank" rel="noopener noreferrer">
                <span class="material-symbols-outlined omnia-topnav__icon" aria-hidden="true">code</span>
                <span>GitHub</span>
            </a>
            <button class="navigation-controls--btn navigation-controls--btn_theme" id="theme-toggle-button"
                    type="button">Switch theme
            </button>
            <div class="navigation-controls--btn navigation-controls--btn_search" id="searchBar" role="button">Search in
                API
            </div>
        </div>
    </header>
</#macro>
