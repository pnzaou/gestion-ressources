<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // Page d accueil du module webservices : elle pointe vers le WSDL et
    // rappelle les operations disponibles.
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <title>Service SOAP &middot; Gestion des ressources</title>
    <style>
        body { font-family: "Segoe UI", Arial, sans-serif; background: #f8fafc; color: #0f172a;
               margin: 0; padding: 40px 24px; line-height: 1.6; }
        .wrap { max-width: 820px; margin: 0 auto; }
        h1 { font-size: 24px; margin: 0 0 4px; }
        p.sub { color: #64748b; margin: 0 0 24px; }
        a.wsdl { display: inline-block; background: #0e7490; color: #fff; font-weight: 600;
                 padding: 10px 18px; border-radius: 8px; text-decoration: none; margin-bottom: 26px; }
        table { border-collapse: collapse; width: 100%; background: #fff;
                border: 1px solid #e2e8f0; border-radius: 12px; overflow: hidden; }
        th { text-align: left; font-size: 11.5px; letter-spacing: .5px; text-transform: uppercase;
             color: #64748b; background: #f1f5f9; padding: 11px 16px; }
        td { padding: 11px 16px; border-top: 1px solid #f1f5f9; font-size: 14px; }
        code { font-family: Consolas, monospace; font-size: 13px; background: #ecfeff;
               color: #155e75; padding: 2px 7px; border-radius: 5px; }
    </style>
</head>
<body>
<div class="wrap">
    <h1>Service SOAP &mdash; Gestion des ressources</h1>
    <p class="sub">Module <code>webservices</code> &middot; JAX-WS (Metro) &middot; messages XML</p>

    <a class="wsdl" href="<%= ctx %>/ressourceWebService?wsdl">Consulter le WSDL</a>

    <table>
        <tr><th>Operation</th><th>Parametres</th><th>Role</th></tr>
        <tr><td><code>getRessource</code></td><td>id</td><td>Lecture unitaire</td></tr>
        <tr><td><code>getAllRessources</code></td><td>&mdash;</td><td>Liste complete</td></tr>
        <tr><td><code>rechercherRessources</code></td><td>motCle</td><td>Recherche</td></tr>
        <tr><td><code>getRessourcesParEtat</code></td><td>etat</td><td>Filtre par disponibilite</td></tr>
        <tr><td><code>saveRessource</code></td><td>ressource</td><td>Creation</td></tr>
        <tr><td><code>updateRessource</code></td><td>id, ressource</td><td>Modification</td></tr>
        <tr><td><code>changerEtatRessource</code></td><td>id</td><td>Bascule de l etat</td></tr>
        <tr><td><code>deleteRessource</code></td><td>id</td><td>Suppression</td></tr>
    </table>

    <p class="sub" style="margin-top:24px">
        Des enveloppes SOAP pretes a envoyer (SoapUI, Postman ou curl) sont
        fournies dans le README du projet, section &laquo;&nbsp;Le module
        webservices&nbsp;&raquo;.
    </p>
</div>
</body>
</html>
