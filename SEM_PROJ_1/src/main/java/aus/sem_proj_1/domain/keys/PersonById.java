package aus.sem_proj_1.domain.keys;

import aus.sem_proj_1.domain.Person;

/**
 * Wrapper-kľúč pre indexovanie osôb podľa ID pacienta.
 * Porovnávanie: lexikograficky podľa pacientId.
 */
public class PersonById implements Comparable<PersonById> {
    private final Person person;
    private final String pacientId;
    
    public PersonById(Person person) {
        this.person = person;
        this.pacientId = person.getPacientId();
    }
    
    public Person getPerson() { return person; }
    public String getPacientId() { return pacientId; }
    
    @Override
    public int compareTo(PersonById other) {
        return this.pacientId.compareTo(other.pacientId);
    }
    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PersonById)) return false;
        PersonById that = (PersonById) o;
        return pacientId.equals(that.pacientId);
    }
    
    @Override
    public int hashCode() {
        return pacientId.hashCode();
    }
    
    @Override
    public String toString() {
        return "PersonById{" + pacientId + "}";
    }
}