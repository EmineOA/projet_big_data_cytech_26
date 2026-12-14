
import streamlit as st

from database import execute_query


st.set_page_config(
    page_title="NYC Yellow Taxi Analytics",
    page_icon="🚕",
    layout="wide",
)

st.title("🚕 NYC Yellow Taxi Analytics")
st.caption("Analyse décisionnelle des taxis jaunes de New York")


def format_number(value, decimals=0):
    """Formate un nombre pour un affichage en français."""
    return f"{value:,.{decimals}f}".replace(",", " ").replace(".", ",")


@st.cache_data(ttl=300)
def load_kpis():
    return execute_query("""
        SELECT
            COUNT(*) AS nombre_courses,
            COALESCE(SUM(total_amount), 0) AS montant_total,
            COALESCE(AVG(total_amount), 0) AS prix_moyen,
            COALESCE(AVG(trip_distance), 0) AS distance_moyenne
        FROM fait_course;
    """)[0]


try:
    kpis = load_kpis()

    st.success("Connexion au Data Warehouse réussie")

    col1, col2, col3, col4 = st.columns(4)

    col1.metric(
        "Nombre de courses",
        format_number(kpis["nombre_courses"]),
    )

    col2.metric(
        "Montant total facturé",
        f'{format_number(kpis["montant_total"], 2)} $',
    )

    col3.metric(
        "Prix moyen",
        f'{format_number(kpis["prix_moyen"], 2)} $',
    )

    col4.metric(
        "Distance moyenne",
        f'{format_number(kpis["distance_moyenne"], 2)} mi',
    )

    st.divider()

    st.subheader("Analyse de l'activité")
    st.info("Les quatre visualisations seront ajoutées ici.")

    if st.button("Actualiser les données"):
        load_kpis.clear()
        st.rerun()

except Exception as error:
    st.error(f"Erreur de connexion ou de requête : {error}")
