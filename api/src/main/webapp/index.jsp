<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // Page d accueil du module api : elle ne sert qu a documenter les URL
    // disponibles. Les vraies reponses de l API sont en JSON.
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <title>API REST &middot; Gestion des ressources</title>
    <style>
        body { font-family: "Segoe UI", Arial, sans-serif; background: #f8fafc; color: #0f172a;
               margin: 0; padding: 40px 24px; line-height: 1.6; }
        .wrap { max-width: 860px; margin: 0 auto; }
        h1 { font-size: 24px; margin: 0 0 4px; }
        p.sub { color: #64748b; margin: 0 0 28px; }
        table { border-collapse: collapse; width: 100%; background: #fff;
                border: 1px solid #e2e8f0; border-radius: 12px; overflow: hidden; }
        th { text-align: left; font-size: 11.5px; letter-spacing: .5px; text-transform: uppercase;
             color: #64748b; background: #f1f5f9; padding: 11px 16px; }
        td { padding: 11px 16px; border-top: 1px solid #f1f5f9; font-size: 14px; }
        code { font-family: Consolas, monospace; font-size: 13px; background: #ecfeff;
               color: #155e75; padding: 2px 7px; border-radius: 5px; }
        .verb { font-weight: 700; font-size: 12px; padding: 2px 8px; border-radius: 5px; color: #fff; }
        .get { background: #0891b2; } .post { background: #16a34a; }
        .put { background: #d97706; } .del { background: #dc2626; }
    </style>
</head>
<body>
<div class="wrap">
    <h1>API REST &mdash; Gestion des ressources</h1>
    <p class="sub">Module <code>api</code> &middot; JAX-RS (RESTEasy) &middot; reponses JSON</p>

    <table>
        <tr><th style="width:90px">Methode</th><th>URL</th><th>Role</th></tr>
        <tr><td><span class="verb get">GET</span></td>
            <td><code><%= ctx %>/rest/ressources</code></td><td>Liste complete</td></tr>
        <tr><td><span class="verb get">GET</span></td>
            <td><code><%= ctx %>/rest/ressources?q=ecran</code></td><td>Recherche</td></tr>
        <tr><td><span class="verb get">GET</span></td>
            <td><code><%= ctx %>/rest/ressources?etat=true</code></td><td>Filtre par disponibilite</td></tr>
        <tr><td><span class="verb get">GET</span></td>
            <td><code><%= ctx %>/rest/ressources/statistiques</code></td><td>Indicateurs du parc</td></tr>
        <tr><td><span class="verb get">GET</span></td>
            <td><code><%= ctx %>/rest/ressources/{id}</code></td><td>Lecture unitaire</td></tr>
        <tr><td><span class="verb post">POST</span></td>
            <td><code><%= ctx %>/rest/ressources</code></td><td>Creation (201)</td></tr>
        <tr><td><span class="verb put">PUT</span></td>
            <td><code><%= ctx %>/rest/ressources/{id}</code></td><td>Modification (200)</td></tr>
        <tr><td><span class="verb put">PUT</span></td>
            <td><code><%= ctx %>/rest/ressources/{id}/etat</code></td><td>Bascule de l etat</td></tr>
        <tr><td><span class="verb del">DELETE</span></td>
            <td><code><%= ctx %>/rest/ressources/{id}</code></td><td>Suppression (204)</td></tr>
    </table>

    <p class="sub" style="margin-top:24px">
        Les requetes pretes a l emploi se trouvent dans <code>api/http/ressources.http</code>
        (executables directement depuis IntelliJ IDEA).
    </p>
</div>
</body>
</html>
