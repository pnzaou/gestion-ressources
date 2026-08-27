<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<%--
    FRAGMENT TILES inséré dans la région "body" de la définition "dashboard".
    Il ne contient NI <html>, NI <head>, NI <body> : ces balises sont écrites
    une seule fois dans baseLayout.jsp.
--%>

<%-- ============ Les cartes d'indicateurs ============ --%>
<section class="stats">

    <div class="stat">
        <div class="stat-icon stat-icon-primary">
            <svg viewBox="0 0 24 24"><path d="M3 7l9-4 9 4-9 4-9-4z"/><path d="M3 12l9 4 9-4"/></svg>
        </div>
        <div>
            <div class="stat-value">${stats.total}</div>
            <div class="stat-label">Ressources enregistrées</div>
        </div>
    </div>

    <div class="stat">
        <div class="stat-icon stat-icon-green">
            <svg viewBox="0 0 24 24"><path d="M20 6L9 17l-5-5" stroke-linecap="round"/></svg>
        </div>
        <div>
            <div class="stat-value">${stats.disponibles}</div>
            <div class="stat-label">Disponibles</div>
        </div>
    </div>

    <div class="stat">
        <div class="stat-icon stat-icon-red">
            <svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="M8 12h8" stroke-linecap="round"/></svg>
        </div>
        <div>
            <div class="stat-value">${stats.indisponibles}</div>
            <div class="stat-label">Indisponibles</div>
        </div>
    </div>

    <div class="stat">
        <div class="stat-icon stat-icon-violet">
            <svg viewBox="0 0 24 24"><path d="M4 6h16M4 12h16M4 18h10" stroke-linecap="round"/></svg>
        </div>
        <div>
            <div class="stat-value">${stats.natures}</div>
            <div class="stat-label">Natures distinctes</div>
        </div>
    </div>

</section>

<%-- ============ Jauge de disponibilité ============ --%>
<section class="card">
    <div class="card-head">
        <h2 class="card-title">Taux de disponibilité du parc</h2>
        <span class="gauge-value">${stats.tauxDisponibilite}&nbsp;%</span>
    </div>
    <div class="card-body">
        <%--
            La largeur de la barre est un pourcentage calculé en Java par
            RessourceServiceImpl.statistiques(). La JSP ne fait qu'afficher :
            aucun calcul métier dans la vue.
        --%>
        <div class="gauge">
            <div class="gauge-fill" style="width: ${stats.tauxDisponibilite}%"></div>
        </div>
        <p class="hint">
            <c:choose>
                <c:when test="${stats.total == 0}">
                    Aucune ressource en base pour l'instant : commencez par en créer une.
                </c:when>
                <c:when test="${stats.tauxDisponibilite >= 75}">
                    Le parc est largement disponible.
                </c:when>
                <c:when test="${stats.tauxDisponibilite >= 40}">
                    Une partie notable du parc est immobilisée.
                </c:when>
                <c:otherwise>
                    Attention : la majorité des ressources sont indisponibles.
                </c:otherwise>
            </c:choose>
        </p>
    </div>
</section>

<%-- ============ Raccourcis par nature ============ --%>
<c:if test="${not empty natures}">
    <section class="card">
        <div class="card-head">
            <h2 class="card-title">Filtrer par nature</h2>
        </div>
        <div class="card-body chips">
            <%--
                La liste vient de la base (SELECT DISTINCT nature), pas d'une
                constante Java.

                <c:url> + <c:param> encodent la valeur pour l'URL : une nature
                contenant un espace ("Matériel informatique") devient
                "Mat%C3%A9riel+informatique" et le lien reste valide.
            --%>
            <c:forEach items="${natures}" var="n">
                <c:url var="lienNature" value="/ressources">
                    <c:param name="nature" value="${n}"/>
                </c:url>
                <a class="chip" href="${lienNature}"><c:out value="${n}"/></a>
            </c:forEach>
        </div>
    </section>
</c:if>

<%-- ============ Dernières ressources ============ --%>
<section class="card">
    <div class="card-head">
        <h2 class="card-title">Aperçu de l'inventaire</h2>
        <a class="btn btn-ghost" href="${ctx}/ressources">Voir tout</a>
    </div>

    <c:choose>
        <c:when test="${empty dernieres}">
            <div class="empty">
                <div class="empty-title">Aucune ressource</div>
                <div>La table <code>ressource</code> est vide.</div>
                <a class="btn btn-primary" href="${ctx}/ressources/nouveau">Créer la première ressource</a>
            </div>
        </c:when>
        <c:otherwise>
            <table class="table">
                <thead>
                <tr>
                    <th>Identifiant</th>
                    <th>Nom</th>
                    <th>Nature</th>
                    <th>État</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach items="${dernieres}" var="r">
                    <tr>
                        <td><span class="code"><c:out value="${r.id}"/></span></td>
                        <td class="strong"><c:out value="${r.nom}"/></td>
                        <td><c:out value="${r.nature}" default="—"/></td>
                        <td>
                            <%-- L'EL lit un booléen via isEtat() : ${r.etat} suffit --%>
                            <c:choose>
                                <c:when test="${r.etat}">
                                    <span class="badge badge-green">Disponible</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge badge-red">Indisponible</span>
                                </c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</section>
