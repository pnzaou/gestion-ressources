<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<%--
    UN SEUL FICHIER POUR CRÉER **ET** MODIFIER.

    Le controller dépose un booléen "modeEdition" dans le Model ; le titre,
    l'URL d'envoi, le champ identifiant et le libellé du bouton s'y adaptent.
    Deux JSP quasi identiques auraient signifié deux fichiers à maintenir.
--%>

<section class="card card-form">

    <div class="card-head">
        <h2 class="card-title">
            <c:choose>
                <c:when test="${modeEdition}">Modifier la ressource</c:when>
                <c:otherwise>Nouvelle ressource</c:otherwise>
            </c:choose>
        </h2>
        <a class="btn btn-ghost" href="${ctx}/ressources">Retour à l'inventaire</a>
    </div>

    <div class="card-body">

        <%--
            L'action change selon le mode :
              création     -> POST /ressources/enregistrer
              modification -> POST /ressources/modifier/{id}
            Deux URL distinctes rendent l'intention explicite côté serveur.
        --%>
        <c:choose>
            <c:when test="${modeEdition}">
                <c:set var="action" value="${ctx}/ressources/modifier/${ressource.id}"/>
            </c:when>
            <c:otherwise>
                <c:set var="action" value="${ctx}/ressources/enregistrer"/>
            </c:otherwise>
        </c:choose>

        <form action="${action}" method="post" class="form-grid">

            <%-- ---------- Identifiant ---------- --%>
            <div class="field">
                <label for="id">Identifiant</label>

                <c:choose>
                    <c:when test="${modeEdition}">
                        <%--
                            En modification l'identifiant est la clé primaire :
                            il est affiché mais non modifiable. "readonly"
                            laisse le champ dans l'envoi du formulaire,
                            contrairement à "disabled" qui l'en exclurait.
                        --%>
                        <input type="text" id="id" name="id"
                               value="<c:out value='${ressource.id}'/>" readonly>
                        <span class="hint">La clé primaire ne peut pas être modifiée.</span>
                    </c:when>
                    <c:otherwise>
                        <input type="text" id="id" name="id" maxlength="40"
                               value="<c:out value='${ressource.id}'/>"
                               placeholder="Laisser vide pour générer automatiquement">
                        <span class="hint">
                            Facultatif : si le champ reste vide, le service génère
                            un code du type <code>RES-4F2A19</code>.
                        </span>
                    </c:otherwise>
                </c:choose>
            </div>

            <%-- ---------- Nom ---------- --%>
            <div class="field">
                <label for="nom">Nom de la ressource <span class="req">*</span></label>
                <input type="text" id="nom" name="nom" maxlength="120" required
                       value="<c:out value='${ressource.nom}'/>"
                       placeholder="Ex. Vidéoprojecteur Epson EB-X51">
                <span class="hint">120 caractères maximum.</span>
            </div>

            <%-- ---------- Nature ---------- --%>
            <div class="field">
                <label for="nature">Nature <span class="req">*</span></label>
                <select id="nature" name="nature" required>
                    <option value="">— Choisir une nature —</option>
                    <%--
                        L'expression ternaire de l'EL ajoute l'attribut
                        "selected" sur la bonne option : la liste se
                        pré-sélectionne toute seule en modification.
                    --%>
                    <c:forEach items="${naturesProposees}" var="n">
                        <option value="<c:out value='${n}'/>" ${ressource.nature == n ? 'selected' : ''}>
                            <c:out value="${n}"/>
                        </option>
                    </c:forEach>
                </select>
                <span class="hint">Catégorie utilisée par les filtres de l'inventaire.</span>
            </div>

            <%-- ---------- État ---------- --%>
            <div class="field">
                <label for="etat">État <span class="req">*</span></label>
                <%--
                    Un <select> plutôt qu'une case à cocher : une case décochée
                    n'est PAS envoyée par le navigateur, ce qui rend le binding
                    d'un booléen ambigu. Avec deux options explicites,
                    Spring reçoit toujours "true" ou "false".
                --%>
                <select id="etat" name="etat" required>
                    <option value="true"  ${ressource.etat ? 'selected' : ''}>Disponible</option>
                    <option value="false" ${not ressource.etat ? 'selected' : ''}>Indisponible</option>
                </select>
                <span class="hint">Correspond à la colonne booléenne <code>etat</code>.</span>
            </div>

            <%-- ---------- Boutons ---------- --%>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">
                    <c:choose>
                        <c:when test="${modeEdition}">Enregistrer les modifications</c:when>
                        <c:otherwise>Créer la ressource</c:otherwise>
                    </c:choose>
                </button>
                <a class="btn btn-ghost" href="${ctx}/ressources">Annuler</a>
            </div>

        </form>
    </div>
</section>
