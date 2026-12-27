// ---- Enums exact values from backend ----

// User service
export const NOM_ROLES = ['VOYAGEUR', 'PARTENAIRE', 'ADMINISTRATEUR'] as const;
export const STATUTS_COMPTE = ['ACTIF', 'INACTIF', 'BLOQUE', 'EN_ATTENTE'] as const;
export const TYPES_PARTENAIRE = ['COMPAGNIE_AERIENNE', 'HOTEL', 'LOUEUR_VOITURE'] as const;
export const TYPES_VOYAGE = ['AVENTURE', 'CULTURE', 'DETENTE', 'AFFAIRES', 'FAMILLE'] as const;

// Destination service
export const TYPES_DESTINATION = ['VILLE', 'REGION', 'ILE'] as const;
export const CATEGORIES_ACTIVITE = ['CULTURE', 'AVENTURE', 'GASTRONOMIE', 'DETENTE', 'NATURE', 'SHOPPING'] as const;

// Flight service
export const STATUTS_COMPAGNIE = ['ACTIVE', 'INACTIVE', 'SUSPENDUE'] as const;
export const STATUTS_VOL = ['PROGRAMME', 'RETARD', 'ANNULE', 'TERMINE'] as const;
export const STATUTS_MODERATION = ['EN_REVISION', 'APPROUVE', 'SUSPENDU'] as const;
export const STATUTS_RES_VOL = ['EN_ATTENTE', 'CONFIRMEE', 'ANNULEE', 'EXPIREE'] as const;

// Hebergement service
export const TYPES_HEBERGEMENT = ['HOTEL', 'APPARTEMENT', 'AUBERGE', 'MAISON_HOTES', 'VILLA'] as const;
export const TYPES_CHAMBRE = ['SIMPLE', 'DOUBLE', 'SUITE', 'FAMILIALE'] as const;
export const STATUTS_RES_HEB = ['EN_ATTENTE', 'CONFIRMEE', 'ANNULEE', 'TERMINEE'] as const;

// Transport service
export const CATEGORIES_VEHICULE = ['ECONOMIQUE', 'SUV', 'LUXE', 'MINIBUS', 'NAVETTE'] as const;
export const STATUTS_VEHICULE = ['DISPONIBLE', 'LOUE', 'MAINTENANCE'] as const;

// Payment service
export const METHODES_PAIEMENT = ['CARTE_BANCAIRE', 'PAYPAL'] as const;
export const STATUTS_PAIEMENT = ['EN_ATTENTE', 'REUSSI', 'ECHOUE', 'REMBOURSE', 'REMBOURSE_PARTIELLEMENT'] as const;
export const STATUTS_FACTURE = ['BROUILLON', 'EMISE', 'PAYEE', 'ANNULEE'] as const;
export const STATUTS_REMBOURSEMENT = ['EN_ATTENTE', 'EFFECTUE', 'REFUSE'] as const;

// Notification service
export const TYPES_NOTIFICATION = [
  'RESERVATION_CREEE',
  'RESERVATION_CONFIRMEE',
  'RESERVATION_ANNULEE',
  'RESERVATION_EXPIREE',
  'VOL_ANNULE',
  'VOL_RETARDE',
  'COMPAGNIE_SUSPENDUE',
  'PAIEMENT_RECU',
  'PAIEMENT_ECHOUE',
  'COMPTE_VALIDE',
  'INFORMATION',
] as const;
export const CANAUX_NOTIFICATION = ['IN_APP', 'EMAIL'] as const;
export const STATUTS_NOTIFICATION = ['EN_ATTENTE', 'ENVOYEE', 'ECHEC'] as const;

// ---- Shared DTO shapes ----
export interface PageResponse<T> {
  content: T[];
  page?: number;
  number?: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface PartenaireResponse {
  id: number;
  nomSociete: string;
  typePartenaire: string;
  numeroFiscal?: string;
}

export interface UserResponse {
  id: number;
  prenom: string;
  nom: string;
  email: string;
  telephone?: string;
  photoProfil?: string;
  nationalite?: string;
  dateNaissance?: string;
  adresse?: string;
  statut: string;
  roles: string[];
  partenaire?: PartenaireResponse | null;
  dateCreation?: string;
  dateModification?: string;
}

export interface PreferenceResponse {
  id: number;
  typeVoyagePrefere?: string;
  destinationPreferee?: string;
  languePreferee?: string;
  devisePreferee?: string;
  budgetMin?: number;
  budgetMax?: number;
  nombreVoyageursPrefere?: number;
}

export interface Coordonnees {
  latitude: number;
  longitude: number;
}

export interface Destination {
  id: string;
  nom: string;
  type: string;
  pays: string;
  codePays?: string;
  description?: string;
  climat?: string;
  meilleureSaison?: string;
  langue?: string;
  devise?: string;
  fuseauHoraire?: string;
  images?: string[];
  coordonnees?: Coordonnees;
  actif: boolean;
}

export interface Activite {
  id: string;
  destinationId: string;
  nom: string;
  description?: string;
  categorie: string;
  prix: number;
  devise?: string;
  lieu?: string;
  horaires?: string;
  images?: string[];
  note: number;
  nombreAvis: number;
}

export interface AvisDestination {
  id: string;
  activiteId: string;
  utilisateurId: string;
  nomUtilisateur: string;
  note: number;
  commentaire?: string;
  dateCreation?: string;
}

export interface MeteoReponse {
  destinationId: string;
  ville: string;
  actuelle?: { temperature: number; condition: string; vent: number; humidite: number };
  previsions?: { date: string; tempMin: number; tempMax: number; condition: string; vent: number }[];
}

export interface Aeroport {
  id: number;
  codeAeroport: string;
  nomAeroport: string;
  ville: string;
  paysAeroport: string;
}

export interface Compagnie {
  id: number;
  nomCompagnie: string;
  codeCompagnie: string;
  paysCompagnie: string;
  partenaireId: number;
  statut: string;
}

export interface Vol {
  id: number;
  numeroVol: string;
  dateHeureDepart: string;
  dateHeureArrivee: string;
  prix: number;
  nbrePlacesTotal: number;
  nbrePlacesDispo: number;
  statutVol: string;
  moderation: string;
  compagnie?: Compagnie;
  aeroportDepart?: Aeroport;
  aeroportArrivee?: Aeroport;
}

export interface Passager {
  id?: number;
  prenom: string;
  nom: string;
  dateNaissance: string;
  numPasseport: string;
  nationalite: string;
  numeroSiege?: string;
}

export interface ReservationVol {
  id: number;
  reference: string;
  userId: number;
  paiementId?: number;
  statutReservation: string;
  montantTotal: number;
  nbrePassagers: number;
  dateCreation?: string;
  dateExpiration?: string;
  vol?: Vol;
  passagers?: Passager[];
}

export interface Hebergement {
  id: number;
  nom: string;
  type: string;
  description?: string;
  adresse: string;
  ville?: string;
  pays?: string;
  latitude?: number;
  longitude?: number;
  etoiles: number;
  partenaireId?: number;
}

export interface Chambre {
  id: number;
  type: string;
  capacite: number;
  prixParNuit: number;
  nombreTotal: number;
  description?: string;
  hebergementId: number;
}

export interface Disponibilite {
  id: number;
  date: string;
  quantiteRestante: number;
  prix: number;
  chambreId: number;
}

export interface Equipement {
  id: number;
  nom: string;
  icone?: string;
}

export interface Photo {
  id: number;
  url: string;
  ordre: number;
  hebergementId: number;
}

export interface AvisHebergement {
  id: number;
  userId?: number;
  note: number;
  commentaire: string;
  dateCreation?: string;
  hebergementId: number;
}

export interface ReservationHebergement {
  id: number;
  userId: number;
  paymentId?: number;
  dateArrivee: string;
  dateDepart: string;
  nbPersonnes: number;
  prixTotal: number;
  statut: string;
  dateCreation?: string;
  chambreId: number;
}

export interface Vehicule {
  id: string;
  marque: string;
  modele: string;
  immatriculation: string;
  nombrePlaces: number;
  prixParJour: number;
  categorie: string;
  statut: string;
  partenaireId?: number;
}

export interface ReservationTransport {
  id: string;
  dateDebut: string;
  dateFin: string;
  prixTotal: number;
  statut: string;
  vehiculeId: string;
  userId: number;
}

export interface AvisTransport {
  id: string;
  commentaire: string;
  note: number;
  vehiculeId: string;
  userId: number;
}

export interface Paiement {
  id: number;
  reference: string;
  reservationId: number;
  reservationReference?: string;
  typeReservation?: string;
  utilisateurId: number;
  montant: number;
  devise: string;
  methodePaiement: string;
  statut: string;
  referenceTransactionPasserelle?: string;
  dateCreation?: string;
}

export interface LigneFacture {
  id?: number;
  designation: string;
  quantite: number;
  prixUnitaire: number;
  sousTotal?: number;
}

export interface Facture {
  id: number;
  numeroFacture: string;
  paiement?: Paiement;
  montantHt: number;
  montantTva: number;
  montantTtc: number;
  statut: string;
  dateEmission?: string;
  lignes: LigneFacture[];
}

export interface Remboursement {
  id: number;
  typeReservation?: string;
  montant: number;
  devise: string;
  methodePaiement: string;
  statut: string;
  montantInitial: number;
  tauxRetenue: number;
  montantRetenu: number;
  montantRembourse: number;
  motif?: string;
  referenceRemboursementPasserelle?: string;
  dateCreation?: string;
  paiementReference?: string;
}

export interface NotificationItem {
  id: number;
  userId: number;
  type: string;
  titre: string;
  message: string;
  canal: string;
  statut: string;
  lue: boolean;
  sourceService?: string;
  referenceId?: string;
  dateCreation?: string;
  dateEnvoi?: string;
  dateLecture?: string;
}
