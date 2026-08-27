<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<%--
    FRAGMENT TILES : barre de navigation.

    L'onglet actif est déterminé par la variable "pageActive" déposée dans le
    Model par le controller (model.addAttribute("pageActive", "ressources")).
    Le fragment reste donc générique : c'est le controller qui décide, pas la vue.
--%>
<nav class="mainnav">
    <div class="mainnav-inner">

        <a href="${ctx}/" class="navlink ${pageActive == 'dashboard' ? 'active' : ''}">
            <svg viewBox="0 0 24 24"><path d="M3 12l9-9 9 9"/><path d="M5 10v10h14V10"/></svg>
            Tableau de bord
        </a>

        <a href="${ctx}/ressources" class="navlink ${pageActive == 'ressources' ? 'active' : ''}">
            <svg viewBox="0 0 24 24"><path d="M3 7l9-4 9 4-9 4-9-4z"/><path d="M3 12l9 4 9-4"/></svg>
            Inventaire
        </a>

        <a href="${ctx}/ressources/nouveau" class="navlink ${pageActive == 'nouveau' ? 'active' : ''}">
            <svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14" stroke-linecap="round"/></svg>
            Nouvelle ressource
        </a>

        <span class="mainnav-spacer"></span>

        <span class="mainnav-tag">Spring&nbsp;MVC&nbsp;&middot;&nbsp;Tiles&nbsp;3&nbsp;&middot;&nbsp;Hibernate</span>
    </div>
</nav>

<%--
    Les messages flash sont affichés dans le fragment de navigation : ils
    apparaissent alors automatiquement sur toutes les pages, sans avoir à
    les recopier dans chaque vue.

    ${succes} et ${erreur} arrivent soit du Model (même requête), soit des
    RedirectAttributes du controller (après une redirection).
--%>
<c:if test="${not empty succes}">
    <div class="page flash">
        <div class="alert alert-success">
            <svg viewBox="0 0 24 24"><path d="M20 6L9 17l-5-5" stroke-linecap="round" stroke-linejoin="round"/></svg>
            <span><c:out value="${succes}"/></span>
        </div>
    </div>
</c:if>
<c:if test="${not empty erreur}">
    <div class="page flash">
        <div class="alert alert-error">
            <svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M12 8v5M12 16h.01" stroke-linecap="round"/></svg>
            <span><c:out value="${erreur}"/></span>
        </div>
    </div>
</c:if>
