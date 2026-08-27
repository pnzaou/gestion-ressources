<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<%-- FRAGMENT TILES inséré dans la région "body" de la définition "ressources". --%>

<%-- ============ Barre d'outils : recherche + filtres + création ============ --%>
<section class="toolbar">

    <%--
        Formulaire de recherche en méthode GET : le mot-clé reste visible dans
        l'URL (/ressources?q=ecran), ce qui rend le résultat partageable et
        « bookmarkable ». Un POST aurait masqué le critère et interdit le F5.
    --%>
    <form class="search" action="${ctx}/ressources" method="get">
        <svg viewBox="0 0 24 24" class="search-icon">
            <circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5" stroke-linecap="round"/>
        </svg>
        <input type="search" name="q" value="<c:out value='${motCle}'/>"
               placeholder="Rechercher par identifiant, nom ou nature...">
        <button type="submit" class="btn btn-primary">Rechercher</button>
        <c:if test="${not empty motCle or not empty natureFiltre or etatFiltre != null}">
            <a class="btn btn-ghost" href="${ctx}/ressources">Réinitialiser</a>
        </c:if>
    </form>

    <a class="btn btn-primary btn-add" href="${ctx}/ressources/nouveau">
        <svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14" stroke-linecap="round"/></svg>
        Ajouter une ressource
    </a>
</section>

<%-- ============ Filtres rapides par état ============ --%>
<section class="filters">
    <span class="filters-label">Filtrer :</span>
    <a class="chip ${empty motCle and empty natureFiltre and etatFiltre == null ? 'chip-active' : ''}"
       href="${ctx}/ressources">Toutes (${stats.total})</a>
    <a class="chip ${etatFiltre == true ? 'chip-active' : ''}"
       href="${ctx}/ressources?etat=true">Disponibles (${stats.disponibles})</a>
    <a class="chip ${etatFiltre == false ? 'chip-active' : ''}"
       href="${ctx}/ressources?etat=false">Indisponibles (${stats.indisponibles})</a>

    <c:forEach items="${natures}" var="n">
        <c:url var="lienNature" value="/ressources">
            <c:param name="nature" value="${n}"/>
        </c:url>
        <a class="chip ${natureFiltre == n ? 'chip-active' : ''}"
           href="${lienNature}"><c:out value="${n}"/></a>
    </c:forEach>
</section>

<%-- ============ Le tableau ============ --%>
<section class="card">
    <div class="card-head">
        <h2 class="card-title">
            <%-- fn:length est une fonction JSTL : elle donne la taille d'une collection --%>
            ${fn:length(ressources)} ressource<c:if test="${fn:length(ressources) > 1}">s</c:if>
            <c:if test="${not empty motCle}">
                pour « <c:out value="${motCle}"/> »
            </c:if>
        </h2>
    </div>

    <c:choose>
        <%-- L'opérateur "empty" couvre à la fois null et « collection vide » --%>
        <c:when test="${empty ressources}">
            <div class="empty">
                <div class="empty-title">Aucune ressource trouvée</div>
                <div>Modifiez votre recherche ou ajoutez une nouvelle ressource.</div>
                <a class="btn btn-primary" href="${ctx}/ressources/nouveau">Ajouter une ressource</a>
            </div>
        </c:when>

        <c:otherwise>
            <table class="table">
                <thead>
                <tr>
                    <th style="width:60px">#</th>
                    <th>Identifiant</th>
                    <th>Nom de la ressource</th>
                    <th>Nature</th>
                    <th>État</th>
                    <th class="ta-right">Actions</th>
                </tr>
                </thead>
                <tbody>

                <%--
                    varStatus expose l'index, le rang (count), first, last...
                    On s'en sert ici pour numéroter les lignes.
                --%>
                <c:forEach items="${ressources}" var="r" varStatus="ligne">
                    <tr>
                        <td class="muted">${ligne.count}</td>

                        <td><span class="code"><c:out value="${r.id}"/></span></td>

                        <td>
                            <div class="identity">
                                <%-- Pastille colorée selon l'état : indice visuel immédiat --%>
                                <div class="avatar ${r.etat ? 'avatar-green' : 'avatar-red'}">
                                    ${fn:toUpperCase(fn:substring(r.nom, 0, 2))}
                                </div>
                                <div>
                                    <div class="identity-name"><c:out value="${r.nom}"/></div>
                                    <div class="identity-sub"><c:out value="${r.nature}" default="—"/></div>
                                </div>
                            </div>
                        </td>

                        <td><c:out value="${r.nature}" default="—"/></td>

                        <td>
                            <c:choose>
                                <c:when test="${r.etat}">
                                    <span class="badge badge-green">Disponible</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge badge-red">Indisponible</span>
                                </c:otherwise>
                            </c:choose>
                        </td>

                        <td class="ta-right">
                            <div class="actions">

                                <a class="icon-btn" href="${ctx}/ressources/etat/${r.id}"
                                   title="Basculer l'état">
                                    <svg viewBox="0 0 24 24">
                                        <path d="M17 2l4 4-4 4"/><path d="M3 11V9a4 4 0 014-4h14"/>
                                        <path d="M7 22l-4-4 4-4"/><path d="M21 13v2a4 4 0 01-4 4H3"/>
                                    </svg>
                                </a>

                                <a class="icon-btn" href="${ctx}/ressources/modifier/${r.id}"
                                   title="Modifier">
                                    <svg viewBox="0 0 24 24">
                                        <path d="M12 20h9"/>
                                        <path d="M16.5 3.5a2.1 2.1 0 013 3L7 19l-4 1 1-4 12.5-12.5z"/>
                                    </svg>
                                </a>

                                <%--
                                    Confirmation JavaScript avant une action
                                    destructrice : c'est le minimum, la vraie
                                    protection reste côté serveur.
                                --%>
                                <a class="icon-btn icon-btn-danger"
                                   href="${ctx}/ressources/supprimer/${r.id}"
                                   title="Supprimer"
                                   onclick="return confirm('Supprimer definitivement la ressource ${r.id} ?');">
                                    <svg viewBox="0 0 24 24">
                                        <path d="M3 6h18"/><path d="M8 6V4h8v2"/>
                                        <path d="M19 6l-1 14H6L5 6"/>
                                    </svg>
                                </a>

                            </div>
                        </td>
                    </tr>
                </c:forEach>

                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</section>
