
const DashboardCard = ({ title, value, description }) => {

    return (
        <div style={{
            backgroundColor: "white",
            padding: "22px",
            borderRadius: "12px",
            boxShadow: "0 2px 8px rgba(0,0,0,0.06)"
        }}>

            <p style={{ color: "#64748b", margin: 0 }}>
                {title}
            </p>

            <h2 style={{
                fontSize: "28px",
                margin: "12px 0",
                color: "#0f172a"
            }}>
                {value}
            </h2>

            <small style={{ color: "#64748b" }}>
                {description}
            </small>

        </div>
    );
};

export default DashboardCard;
