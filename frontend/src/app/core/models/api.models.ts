import { CvProcessingStatus, SelectionStatus, Specialty, SeniorityLevel, RequestStatus, ContractType, Priority, NotificationType, Role } from './enums';

export interface AuthRequest { email: string; password: string; }
export interface RegisterRequest { email: string; password: string; firstName: string; lastName: string; role: Role; department: string; }
export interface AuthResponse { token: string; email: string; firstName: string; lastName: string; role: Role; department: string; }

export interface CvResponse {
  id: number; candidateId: number | null; candidateName: string | null;
  originalFileName: string; receptionDate: string;
  processingStatus: CvProcessingStatus; selectionStatus: SelectionStatus;
  selectionMotive: string | null; department: string;
  candidateSpecialty: Specialty | null; candidateSeniority: SeniorityLevel | null;
  yearsOfExperience: number | null; skills: string | null;
  recruitmentRequestId: number | null; createdAt: string;
  source: string | null;
  candidateEmail: string | null;
  recruitmentRequestTitle: string | null;
}
export interface CvSimilarityResult { cv: CvResponse; score: number; }

export interface JobDescriptionResponse {
  id: number; title: string; contractType: ContractType; specialty: Specialty;
  seniorityLevel: SeniorityLevel; minYearsExperience: number;
  technicalSkills: string; softSkills: string; numberOfPositions: number; description: string | null;
}
export interface RecruitmentRequestResponse {
  id: number; requestedByName: string; requestedByEmail: string;
  jobDescription: JobDescriptionResponse; status: RequestStatus;
  deadline: string; priority: Priority; department: string;
  cvCount: number; published: boolean; createdAt: string;
}
export interface JobDescriptionDto {
  title: string; contractType: ContractType; specialty: Specialty;
  seniorityLevel: SeniorityLevel; minYearsExperience: number;
  technicalSkills: string; softSkills: string; numberOfPositions: number; description?: string;
}
export interface RecruitmentRequestDto {
  jobDescription: JobDescriptionDto; deadline: string; priority: Priority; department: string;
}

export interface DashboardResponse {
  totalCvReceived: number; cvProcessed: number; cvPending: number;
  requestsPending: number; requestsInProgress: number; requestsClosed: number;
  overdueRequests: number; candidatesRetained: number;
}
export interface NotificationResponse {
  id: number; type: NotificationType; message: string; read: boolean;
  relatedEntityId: number | null; relatedEntityType: string | null; createdAt: string;
}
export interface Page<T> {
  content: T[]; totalElements: number; totalPages: number;
  size: number; number: number; first: boolean; last: boolean;
}
