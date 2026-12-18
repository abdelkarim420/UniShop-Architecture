package tn.unishop.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import tn.unishop.service.ProduitService;
import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/produits")
public class CatalogueServlet extends HttpServlet {
    private final ProduitService produitService = new ProduitService();
    @Override protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        try {
            request.setAttribute("produits", produitService.lister());
            request.getRequestDispatcher("/WEB-INF/views/catalogue.jsp").forward(request, response);
        } catch (SQLException e) { throw new ServletException("Impossible de charger le catalogue.", e); }
    }
}
