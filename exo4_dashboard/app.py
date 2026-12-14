import streamlit as st
import pandas as pd
import plotly.express as px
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


@st.cache_data(ttl=300)
def load_hourly_trips():
    """Charge le nombre de courses par heure."""

    rows = execute_query("""
        SELECT
            EXTRACT(HOUR FROM pickup_datetime)::int AS heure,
            COUNT(*) AS nombre_courses
        FROM fait_course
        GROUP BY heure
        ORDER BY heure;
    """)

    return pd.DataFrame(rows)


@st.cache_data(ttl=300)
def load_borough_trips():
    """Charge le nombre de courses par arrondissement."""
    rows = execute_query("""
        SELECT
            a.nom AS arrondissement,
            COUNT(*) AS nombre_courses
        FROM fait_course f
        JOIN dim_zone z
            ON f.pu_location_id = z.location_id
        JOIN dim_arrondissement a
            ON z.arrondissement_id = a.arrondissement_id
        GROUP BY a.nom
        ORDER BY nombre_courses DESC;
    """)

    return pd.DataFrame(rows, columns=["arrondissement", "nombre_courses"])


@st.cache_data(ttl=300)
def load_daily_amounts():
    """Charge les montants facturés et les courses par jour."""
    rows = execute_query("""
        SELECT
            d.date_complete AS jour,
            SUM(f.total_amount) AS montant_total,
            COUNT(*) AS nombre_courses
        FROM fait_course f
        JOIN dim_date d ON f.date_id = d.date_id
        GROUP BY d.date_complete
        ORDER BY jour;
    """)

    daily = pd.DataFrame(
        rows, columns=["jour", "montant_total", "nombre_courses"]
    )
    daily["jour"] = pd.to_datetime(daily["jour"])
    daily["montant_total"] = daily["montant_total"].astype(float)
    return daily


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

    hourly_trips = load_hourly_trips()

    fig_hourly = px.bar(
        hourly_trips,
        x="heure",
        y="nombre_courses",
        title="Nombre de courses par heure",
        labels={
            "heure": "Heure de prise en charge",
            "nombre_courses": "Nombre de courses",
        },
        color_discrete_sequence=["#F5C518"],
        template="plotly_dark",
    )

    fig_hourly.update_layout(
        xaxis=dict(dtick=1),
        height=400,
        showlegend=False,
    )

    st.plotly_chart(fig_hourly, use_container_width=True)

    borough_trips = load_borough_trips()

    fig_borough = px.bar(
        borough_trips,
        x="nombre_courses",
        y="arrondissement",
        orientation="h",
        title="Nombre de courses par arrondissement",
        labels={
            "arrondissement": "Arrondissement de départ",
            "nombre_courses": "Nombre de courses",
        },
        color_discrete_sequence=["#F5C518"],
        template="plotly_dark",
    )

    fig_borough.update_layout(
        height=400,
        showlegend=False,
        yaxis=dict(categoryorder="total ascending"),
    )

    st.plotly_chart(fig_borough, use_container_width=True)

    daily_amounts = load_daily_amounts()

    fig_daily = px.line(
        daily_amounts,
        x="jour",
        y="montant_total",
        title="Évolution quotidienne des montants facturés",
        labels={
            "jour": "Date de prise en charge",
            "montant_total": "Montant facturé ($)",
            "nombre_courses": "Nombre de courses",
        },
        hover_data={"nombre_courses": True},
        markers=True,
        color_discrete_sequence=["#F5C518"],
        template="plotly_dark",
    )

    fig_daily.update_layout(
        height=400,
        showlegend=False,
        yaxis=dict(tickformat=",.0f", ticksuffix=" $"),
        xaxis=dict(tickformat="%d/%m"),
    )

    st.plotly_chart(fig_daily, use_container_width=True)

    if st.button("Actualiser les données"):
        load_kpis.clear()
        load_hourly_trips.clear()
        load_borough_trips.clear()
        load_daily_amounts.clear()
        st.rerun()

except Exception as error:
    st.error(f"Erreur de connexion ou de requête : {error}")
