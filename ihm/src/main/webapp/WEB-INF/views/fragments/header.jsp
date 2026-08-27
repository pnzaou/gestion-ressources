<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<%--
    FRAGMENT TILES : bandeau supérieur.
    Inséré dans la région "header" du baseLayout, il s'affiche donc à
    l'identique sur les quatre pages de l'application.

    ${title} et ${soustitre} sont les attributs de la définition Tiles de la
    page courante, rendus disponibles par les <tiles:importAttribute> placés
    en tête de baseLayout.jsp : un même fragment, un contenu qui s'adapte.
--%>
<header class="topbar">
    <div class="topbar-inner">

        <a href="${ctx}/" class="brand">
            <span class="brand-logo">
                <svg viewBox="0 0 24 24">
                    <path d="M3 7l9-4 9 4-9 4-9-4z"/>
                    <path d="M3 12l9 4 9-4"/>
                    <path d="M3 17l9 4 9-4"/>
                </svg>
            </span>
            <span>
                <span class="brand-name">ISI Ressources</span>
                <span class="brand-sub">Inventaire et disponibilité</span>
            </span>
        </a>

        <div class="topbar-page">
            <div class="topbar-title">${title}</div>
            <div class="topbar-sub">${soustitre}</div>
        </div>

        <div class="topbar-user">
            <div class="user-avatar">GR</div>
            <div>
                <div class="user-name">Gestionnaire</div>
                <div class="user-role">Administrateur</div>
            </div>
        </div>

    </div>
</header>
