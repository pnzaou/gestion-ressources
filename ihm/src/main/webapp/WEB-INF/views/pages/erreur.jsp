<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<%--
    Page affichée par les @ExceptionHandler du controller.
    Le message lui-même est déjà rendu par le bandeau d'alerte de menu.jsp
    (attribut "erreur") : on ne le répète pas, on propose la suite.
--%>
<section class="card">
    <div class="card-body empty">
        <div class="empty-icon">
            <svg viewBox="0 0 24 24">
                <circle cx="12" cy="12" r="9"/><path d="M12 8v5M12 16h.01" stroke-linecap="round"/>
            </svg>
        </div>
        <div class="empty-title">L'opération n'a pas abouti</div>
        <div>
            La ressource demandée est introuvable, ou le serveur de base de données
            n'a pas répondu.
        </div>

        <%-- Détail technique affiché seulement s'il existe (panne technique) --%>
        <c:if test="${not empty detail}">
            <pre class="trace"><c:out value="${detail}"/></pre>
        </c:if>

        <div class="form-actions">
            <a class="btn btn-primary" href="${ctx}/ressources">Retour à l'inventaire</a>
            <a class="btn btn-ghost" href="${ctx}/">Tableau de bord</a>
        </div>
    </div>
</section>
