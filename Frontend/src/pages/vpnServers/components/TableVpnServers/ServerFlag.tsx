import styles from "./TableVpnServers.module.css";

interface ServerFlagProps {
    code: string;
}

export default function ServerFlag({ code }: ServerFlagProps) {
    return (
        <div className={styles.planet}>
            <img
                className={styles.flag}
                src={`https://purecatamphetamine.github.io/country-flag-icons/3x2/${code.toUpperCase()}.svg`}
                width="24"
                alt={code}
            />
        </div>
    );
}
