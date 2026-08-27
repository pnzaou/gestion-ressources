<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%-- Taglib Apache Tiles : fournie par la dépendance tiles-jsp --%>
<%@ taglib prefix="tiles" uri="http://tiles.apache.org/tags-tiles" %>

<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<%--
    importAttribute recopie des attributs Tiles dans la portée "request".

    Pourquoi ? Les fragments inclus par <tiles:insertAttribute> (header.jsp,
    menu.jsp, footer.jsp) sont rendus dans leur propre contexte : la balise
    <tiles:getAsString> n'y voit plus les attributs de la définition.
    En les important ici, dans le template, ils deviennent de simples
    variables EL (${title}, ${soustitre}) accessibles par tous les fragments.
--%>
<tiles:importAttribute name="title" scope="request" ignore="true"/>
<tiles:importAttribute name="soustitre" scope="request" ignore="true"/>

<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">

    <%-- Le titre vient de la définition Tiles de la page courante --%>
    <title>${title} &middot; Gestion des ressources</title>

    <link rel="stylesheet" href="${ctx}/resources/css/style.css">
</head>
<body>

<%--
    ==================================================================
     LE SQUELETTE DE TOUTES LES PAGES
    ==================================================================
     Chaque <tiles:insertAttribute> est un TROU que Tiles remplit avec
     le fragment JSP indiqué dans tiles.xml pour la page en cours.

     Ce fichier est écrit une seule fois : ajouter une page à
     l'application ne demande plus de recopier l'en-tête et le pied.
--%>

<%-- Région 1 : bandeau supérieur (identique sur toutes les pages) --%>
<tiles:insertAttribute name="header"/>

<%-- Région 2 : barre de navigation + messages flash --%>
<tiles:insertAttribute name="menu"/>

<%-- Région 3 : le contenu, seul élément qui change vraiment d'une page à l'autre --%>
<main class="page">
    <tiles:insertAttribute name="body"/>
</main>

<%-- Région 4 : pied de page (identique sur toutes les pages) --%>
<tiles:insertAttribute name="footer"/>

</body>
</html>
